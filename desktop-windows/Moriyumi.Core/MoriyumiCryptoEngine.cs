using System.Security.Cryptography;
using System.Text;

namespace Moriyumi.Core;

/// <summary>
/// 100% wire-compatible with Android MoriyumiSecurityEngine (Kotlin):
///   Envelope format: "MYV2:&lt;saltHex(16B)&gt;:&lt;ivHex(12B)&gt;:&lt;ciphertext+gcmTag(16B)Hex&gt;"
///   KDF: PBKDF2-HMAC-SHA256, 120,000 iterations, 256-bit key.
///   Cipher: AES-256-GCM (12-byte IV, 16-byte authentication tag appended to ciphertext).
/// </summary>
public static class MoriyumiCryptoEngine
{
    private const int Pbkdf2Iterations = 120_000;
    private const int KeyBytes = 32;
    private const int IvBytes = 12;
    private const int TagBytes = 16;

    public static string GenerateSaltHex(int byteCount = 16)
    {
        var buf = RandomNumberGenerator.GetBytes(byteCount);
        return Convert.ToHexString(buf).ToLowerInvariant();
    }

    public static string HashPin(string pin, string saltHex)
    {
        var salt = Convert.FromHexString(saltHex.Trim());
        var derived = Rfc2898DeriveBytes.Pbkdf2(
            password: Encoding.UTF8.GetBytes(pin),
            salt: salt,
            iterations: Pbkdf2Iterations,
            hashAlgorithm: HashAlgorithmName.SHA256,
            outputLength: KeyBytes);
        return Convert.ToHexString(derived).ToLowerInvariant();
    }

    public static bool VerifyPin(string candidatePin, string saltHex, string expectedHashHex)
    {
        if (string.IsNullOrWhiteSpace(candidatePin) || string.IsNullOrWhiteSpace(saltHex) || string.IsNullOrWhiteSpace(expectedHashHex))
            return false;
        try
        {
            var actual = Convert.FromHexString(HashPin(candidatePin, saltHex));
            var expected = Convert.FromHexString(expectedHashHex.Trim());
            return CryptographicOperations.FixedTimeEquals(actual, expected);
        }
        catch
        {
            return false;
        }
    }

    public static string EncryptAesGcmHex(string plaintext, string passphrase)
    {
        var saltHex = GenerateSaltHex(16);
        var key = Convert.FromHexString(HashPin(passphrase, saltHex));
        var iv = RandomNumberGenerator.GetBytes(IvBytes);
        var plainBytes = Encoding.UTF8.GetBytes(plaintext);
        var cipherBytes = new byte[plainBytes.Length];
        var tag = new byte[TagBytes];

        using var aes = new AesGcm(key, TagBytes);
        aes.Encrypt(iv, plainBytes, cipherBytes, tag);

        var combined = new byte[cipherBytes.Length + tag.Length];
        Buffer.BlockCopy(cipherBytes, 0, combined, 0, cipherBytes.Length);
        Buffer.BlockCopy(tag, 0, combined, cipherBytes.Length, tag.Length);

        return $"MYV2:{saltHex}:{Convert.ToHexString(iv).ToLowerInvariant()}:{Convert.ToHexString(combined).ToLowerInvariant()}";
    }

    public static string DecryptAesGcmHex(string envelope, string passphrase)
    {
        var parts = envelope.Trim().Split(':');
        if (parts.Length != 4 || parts[0] != "MYV2")
            throw new FormatException("تنسيق النسخة المشفّرة غير صالح");

        var key = Convert.FromHexString(HashPin(passphrase, parts[1]));
        var iv = Convert.FromHexString(parts[2]);
        var combined = Convert.FromHexString(parts[3]);
        if (combined.Length < TagBytes)
            throw new CryptographicException("حجم البيانات المشفّرة غير صالح");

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
}
