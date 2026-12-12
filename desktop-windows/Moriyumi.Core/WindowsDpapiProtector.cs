using System.Runtime.InteropServices;
using System.Security.Cryptography;
using System.Text;

namespace Moriyumi.Core;

/// <summary>
/// Zero-dependency Windows DPAPI (CurrentUser scope) protector via crypt32.dll P/Invoke (SEC-08).
/// Protects local standard-mode vault files at rest without hardcoded encryption keys.
/// </summary>
public static class WindowsDpapiProtector
{
    public const string EnvelopePrefix = "MYDPAPI1:";
    private static readonly byte[] Entropy = Encoding.UTF8.GetBytes("VAELITH-WINDOWS-DPAPI-V1");
    private const int CryptProtectUiForbidden = 0x01;

    [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
    private struct DataBlob
    {
        public int CbData;
        public IntPtr PbData;
    }

    [DllImport("crypt32.dll", SetLastError = true, CharSet = CharSet.Unicode)]
    private static extern bool CryptProtectData(
        ref DataBlob pDataIn,
        string? szDataDescr,
        ref DataBlob pOptionalEntropy,
        IntPtr pvReserved,
        IntPtr pPromptStruct,
        int dwFlags,
        out DataBlob pDataOut);

    [DllImport("crypt32.dll", SetLastError = true, CharSet = CharSet.Unicode)]
    private static extern bool CryptUnprotectData(
        ref DataBlob pDataIn,
        IntPtr ppszDataDescr,
        ref DataBlob pOptionalEntropy,
        IntPtr pvReserved,
        IntPtr pPromptStruct,
        int dwFlags,
        out DataBlob pDataOut);

    [DllImport("kernel32.dll", SetLastError = true)]
    private static extern IntPtr LocalFree(IntPtr hMem);

    public static bool IsSupported => OperatingSystem.IsWindows();

    public static string ProtectText(string plaintext)
    {
        if (!IsSupported)
            throw new PlatformNotSupportedException("Windows DPAPI is only available on Windows.");
        var plainBytes = Encoding.UTF8.GetBytes(plaintext);
        var protectedBytes = ProtectBytes(plainBytes);
        return EnvelopePrefix + Convert.ToBase64String(protectedBytes);
    }

    public static string UnprotectText(string envelope)
    {
        if (!IsSupported)
            throw new PlatformNotSupportedException("Windows DPAPI is only available on Windows.");
        var trimmed = envelope.Trim();
        if (!trimmed.StartsWith(EnvelopePrefix, StringComparison.Ordinal))
            throw new FormatException("Invalid DPAPI envelope prefix.");
        var b64 = trimmed.Substring(EnvelopePrefix.Length);
        var cipherBytes = Convert.FromBase64String(b64);
        var plainBytes = UnprotectBytes(cipherBytes);
        return Encoding.UTF8.GetString(plainBytes);
    }

    private static byte[] ProtectBytes(byte[] plainBytes)
    {
        var inBlob = ToBlob(plainBytes);
        var entropyBlob = ToBlob(Entropy);
        var outBlob = default(DataBlob);
        try
        {
            if (!CryptProtectData(ref inBlob, "VaelithVault", ref entropyBlob, IntPtr.Zero, IntPtr.Zero, CryptProtectUiForbidden, out outBlob))
            {
                throw new CryptographicException($"DPAPI CryptProtectData failed (Win32={Marshal.GetLastWin32Error()}).");
            }
            var result = new byte[outBlob.CbData];
            Marshal.Copy(outBlob.PbData, result, 0, outBlob.CbData);
            return result;
        }
        finally
        {
            FreeInputBlob(inBlob);
            FreeInputBlob(entropyBlob);
            if (outBlob.PbData != IntPtr.Zero) LocalFree(outBlob.PbData);
        }
    }

    private static byte[] UnprotectBytes(byte[] cipherBytes)
    {
        var inBlob = ToBlob(cipherBytes);
        var entropyBlob = ToBlob(Entropy);
        var outBlob = default(DataBlob);
        try
        {
            if (!CryptUnprotectData(ref inBlob, IntPtr.Zero, ref entropyBlob, IntPtr.Zero, IntPtr.Zero, CryptProtectUiForbidden, out outBlob))
            {
                throw new CryptographicException($"DPAPI CryptUnprotectData failed (Win32={Marshal.GetLastWin32Error()}).");
            }
            var result = new byte[outBlob.CbData];
            Marshal.Copy(outBlob.PbData, result, 0, outBlob.CbData);
            return result;
        }
        finally
        {
            FreeInputBlob(inBlob);
            FreeInputBlob(entropyBlob);
            if (outBlob.PbData != IntPtr.Zero) LocalFree(outBlob.PbData);
        }
    }

    private static DataBlob ToBlob(byte[] bytes)
    {
        var ptr = Marshal.AllocHGlobal(bytes.Length);
        Marshal.Copy(bytes, 0, ptr, bytes.Length);
        return new DataBlob { CbData = bytes.Length, PbData = ptr };
    }

    private static void FreeInputBlob(DataBlob blob)
    {
        if (blob.PbData != IntPtr.Zero)
        {
            Marshal.FreeHGlobal(blob.PbData);
        }
    }
}
