using System.Security.Cryptography;
using System.Text;

namespace Moriyumi.Core;

/// <summary>
/// Wire-compatible with Android MoriyumiSecurityEngine (Kotlin):
///   - MYV3: "MYV3:&lt;iters&gt;:&lt;saltHex(16..64B)&gt;:&lt;ivHex(12B)&gt;:&lt;ciphertext+gcmTag(16B)Hex&gt;"
///           PBKDF2-HMAC-SHA256 (600,000 iterations), domain-separated passphrase ("MYV3-BACKUP:" + pass),
///           and AAD = "MYV3:&lt;iters&gt;:&lt;saltHex&gt;" bound to AES-256-GCM.
///   - MYV2 (legacy read compatibility): "MYV2:&lt;saltHex&gt;:&lt;ivHex(12B)&gt;:&lt;ciphertext+gcmTagHex&gt;" (120,000 iters).
///   - PIN hashes: "v3:600000:&lt;hex&gt;" for new/upgraded PINs with transparent legacy 120k verification.
/// </summary>
public static class MoriyumiCryptoEngine
{
    public const int Pbkdf2IterationsV3 = 600_000;
    public const int Pbkdf2IterationsLegacy = 120_000;
    public const int MinAllowedIterations = 100_000;
    public const int MaxAllowedIterations = 2_000_000;
    public const int MinNewPinLength = 6;
    public const int MaxEnvelopeChars = 50_000_000;

    private const int KeyBytes = 32;
    private const int IvBytes = 12;
    private const int TagBytes = 16;

    public static string GenerateSaltHex(int byteCount = 16)
    {
        if (byteCount < 16 || byteCount > 64)
            throw new ArgumentOutOfRangeException(nameof(byteCount), "Salt length must be 16..64 bytes.");
        var buf = RandomNumberGenerator.GetBytes(byteCount);
        return Convert.ToHexString(buf).ToLowerInvariant();
    }

    public static bool ValidateNewPin(string? pin) =>
        !string.IsNullOrWhiteSpace(pin) && pin.Trim().Length >= MinNewPinLength && pin.Trim().Length <= 64;

    private static byte[] DerivePbkdf2(string password, string saltHex, int iterations)
    {
        var salt = Convert.FromHexString(saltHex.Trim());
        return Rfc2898DeriveBytes.Pbkdf2(
            password: Encoding.UTF8.GetBytes(password),
            salt: salt,
            iterations: iterations,
            hashAlgorithm: HashAlgorithmName.SHA256,
            outputLength: KeyBytes);
    }

    public static string HashPin(string pin, string saltHex)
    {
        var derived = DerivePbkdf2(pin, saltHex, Pbkdf2IterationsV3);
        try
        {
            return $"v3:{Pbkdf2IterationsV3}:{Convert.ToHexString(derived).ToLowerInvariant()}";
        }
        finally
        {
            CryptographicOperations.ZeroMemory(derived);
        }
    }

    public static bool VerifyPin(string candidatePin, string saltHex, string expectedHashHex)
    {
        if (string.IsNullOrWhiteSpace(candidatePin) || string.IsNullOrWhiteSpace(saltHex) || string.IsNullOrWhiteSpace(expectedHashHex))
            return false;
        try
        {
            var trimmed = expectedHashHex.Trim();
            if (trimmed.StartsWith("v3:", StringComparison.Ordinal))
            {
                var parts = trimmed.Split(':');
                if (parts.Length != 3) return false;
                if (!int.TryParse(parts[1], out var iters) || iters < MinAllowedIterations || iters > MaxAllowedIterations)
                    return false;
                var expected = Convert.FromHexString(parts[2]);
                var actual = DerivePbkdf2(candidatePin, saltHex, iters);
                try
                {
                    return CryptographicOperations.FixedTimeEquals(actual, expected);
                }
                finally
                {
                    CryptographicOperations.ZeroMemory(actual);
                    CryptographicOperations.ZeroMemory(expected);
                }
            }
            else
            {
                var expected = Convert.FromHexString(trimmed);
                var actual = DerivePbkdf2(candidatePin, saltHex, Pbkdf2IterationsLegacy);
                try
                {
                    return CryptographicOperations.FixedTimeEquals(actual, expected);
                }
                finally
                {
                    CryptographicOperations.ZeroMemory(actual);
                    CryptographicOperations.ZeroMemory(expected);
                }
            }
        }
        catch
        {
            return false;
        }
    }

    /// <summary>
    /// Authenticated MYV3 backup encryption (600,000 PBKDF2 + AAD-bound header), wire-compatible with Android.
    /// </summary>
    public static string EncryptAesGcmHex(string plaintext, string passphrase)
    {
        if (string.IsNullOrWhiteSpace(passphrase))
            throw new ArgumentException("Passphrase must not be blank.", nameof(passphrase));
        var saltHex = GenerateSaltHex(16);
        var key = DerivePbkdf2($"MYV3-BACKUP:{passphrase}", saltHex, Pbkdf2IterationsV3);
        try
        {
            var iv = RandomNumberGenerator.GetBytes(IvBytes);
            var aad = $"MYV3:{Pbkdf2IterationsV3}:{saltHex}";
            var aadBytes = Encoding.UTF8.GetBytes(aad);
            var plainBytes = Encoding.UTF8.GetBytes(plaintext);
            var cipherBytes = new byte[plainBytes.Length];
            var tag = new byte[TagBytes];

            using var aes = new AesGcm(key, TagBytes);
            aes.Encrypt(iv, plainBytes, cipherBytes, tag, aadBytes);

            var combined = new byte[cipherBytes.Length + tag.Length];
            Buffer.BlockCopy(cipherBytes, 0, combined, 0, cipherBytes.Length);
            Buffer.BlockCopy(tag, 0, combined, cipherBytes.Length, tag.Length);

            return $"{aad}:{Convert.ToHexString(iv).ToLowerInvariant()}:{Convert.ToHexString(combined).ToLowerInvariant()}";
        }
        finally
        {
            CryptographicOperations.ZeroMemory(key);
        }
    }

    public static string DecryptAesGcmHex(string envelope, string passphrase)
    {
        var trimmed = envelope.Trim();
        if (trimmed.Length > MaxEnvelopeChars)
            throw new FormatException("حجم النسخة المشفّرة يتجاوز الحد الآمن");
        var parts = trimmed.Split(':');

        if (parts.Length == 5 && parts[0] == "MYV3")
        {
            if (!int.TryParse(parts[1], out var iters) || iters < MinAllowedIterations || iters > MaxAllowedIterations)
                throw new FormatException("عدد دورات KDF خارج النطاق الآمن");
            var saltHex = parts[2];
            var saltBytes = Convert.FromHexString(saltHex);
            if (saltBytes.Length < 16 || saltBytes.Length > 64)
                throw new FormatException("طول الملح غير صالح");
            var iv = Convert.FromHexString(parts[3]);
            if (iv.Length != IvBytes)
                throw new FormatException("طول IV غير صالح");
            var combined = Convert.FromHexString(parts[4]);
            if (combined.Length < TagBytes)
                throw new CryptographicException("حجم البيانات المشفّرة غير صالح");

            var key = DerivePbkdf2($"MYV3-BACKUP:{passphrase}", saltHex, iters);
            try
            {
                var aadBytes = Encoding.UTF8.GetBytes($"MYV3:{iters}:{saltHex}");
                var cipherLen = combined.Length - TagBytes;
                var cipherBytes = new byte[cipherLen];
                var tag = new byte[TagBytes];
                Buffer.BlockCopy(combined, 0, cipherBytes, 0, cipherLen);
                Buffer.BlockCopy(combined, cipherLen, tag, 0, TagBytes);

                var plainBytes = new byte[cipherLen];
                using var aes = new AesGcm(key, TagBytes);
                aes.Decrypt(iv, cipherBytes, tag, plainBytes, aadBytes);
                return Encoding.UTF8.GetString(plainBytes);
            }
            finally
            {
                CryptographicOperations.ZeroMemory(key);
            }
        }

        if (parts.Length == 4 && parts[0] == "MYV2")
        {
            var saltBytes = Convert.FromHexString(parts[1]);
            if (saltBytes.Length < 8 || saltBytes.Length > 64)
                throw new FormatException("طول الملح غير صالح");
            var iv = Convert.FromHexString(parts[2]);
            if (iv.Length != IvBytes)
                throw new FormatException("طول IV غير صالح");
            var combined = Convert.FromHexString(parts[3]);
            if (combined.Length < TagBytes)
                throw new CryptographicException("حجم البيانات المشفّرة غير صالح");

            var key = DerivePbkdf2(passphrase, parts[1], Pbkdf2IterationsLegacy);
            try
            {
                var cipherLen = combined.Length - TagBytes;
                var cipherBytes = new byte[cipherLen];
                var tag = new byte[TagBytes];
                Buffer.BlockCopy(combined, 0, cipherBytes, 0, cipherLen);
                Buffer.BlockCopy(combined, cipherLen, tag, 0, TagBytes);

                var plainBytes = new byte[cipherLen];
                using var aes = new AesGcm(key, TagBytes);
                aes.Decrypt(iv, cipherBytes, tag, plainBytes);
                return Encoding.UTF8.GetString(plainBytes);
            }
            finally
            {
                CryptographicOperations.ZeroMemory(key);
            }
        }

        throw new FormatException("تنسيق النسخة المشفّرة غير صالح");
    }
}
