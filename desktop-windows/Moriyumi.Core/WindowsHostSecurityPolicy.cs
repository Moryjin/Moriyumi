namespace Moriyumi.Core;

public enum NavigationDecision
{
    AllowInternal,
    OpenExternalBrowser,
    Block,
}

/// <summary>
/// Stage W (SEC-01 & SEC-02): Pure, unit-testable security policy enforcing WebView2 origin
/// validation, navigation confinement, message-size caps, launch-file confinement, and
/// native host session authorization with escalating failed-PIN lockout.
/// </summary>
public static class WindowsHostSecurityPolicy
{
    public const string AllowedAppHost = "app.moriyumi.local";
    public const string AllowedAppOrigin = "https://app.moriyumi.local";
    public const int MaxWebMessageBytes = 10 * 1024 * 1024; // 10 MB

    private static readonly HashSet<string> ActionsAllowedWhileLocked = new(StringComparer.Ordinal)
    {
        "loadVault",
        "verifyPin",
        "getIntegrationStatus",
        "lockVault",
    };

    public static bool IsAllowedMessageSource(string? sourceUri)
    {
        if (string.IsNullOrWhiteSpace(sourceUri)) return false;
        if (!Uri.TryCreate(sourceUri.Trim(), UriKind.Absolute, out var uri)) return false;
        return uri.Scheme.Equals("https", StringComparison.OrdinalIgnoreCase)
            && uri.Host.Equals(AllowedAppHost, StringComparison.OrdinalIgnoreCase)
            && uri.IsDefaultPort;
    }

    public static bool IsWithinMessageSizeLimit(string? rawJson)
    {
        if (rawJson is null) return false;
        return System.Text.Encoding.UTF8.GetByteCount(rawJson) <= MaxWebMessageBytes;
    }

    public static NavigationDecision ClassifyNavigation(string? targetUri)
    {
        if (string.IsNullOrWhiteSpace(targetUri)) return NavigationDecision.Block;
        if (!Uri.TryCreate(targetUri.Trim(), UriKind.Absolute, out var uri)) return NavigationDecision.Block;

        if (uri.Scheme.Equals("https", StringComparison.OrdinalIgnoreCase)
            && uri.Host.Equals(AllowedAppHost, StringComparison.OrdinalIgnoreCase)
            && uri.IsDefaultPort)
        {
            return NavigationDecision.AllowInternal;
        }

        if (uri.Scheme.Equals("https", StringComparison.OrdinalIgnoreCase)
            || uri.Scheme.Equals("http", StringComparison.OrdinalIgnoreCase))
        {
            return NavigationDecision.OpenExternalBrowser;
        }

        // Block file://, javascript:, data:, edge://, about:, etc.
        return NavigationDecision.Block;
    }

    public static bool IsActionAllowedWhileLocked(string? action) =>
        !string.IsNullOrWhiteSpace(action) && ActionsAllowedWhileLocked.Contains(action.Trim());

    public static bool IsAllowedLaunchImportPath(string? requestedPath, string? pendingLaunchPath)
    {
        if (string.IsNullOrWhiteSpace(requestedPath) || string.IsNullOrWhiteSpace(pendingLaunchPath))
            return false;
        try
        {
            var reqFull = Path.GetFullPath(requestedPath.Trim());
            var pendingFull = Path.GetFullPath(pendingLaunchPath.Trim());
            return string.Equals(reqFull, pendingFull, StringComparison.OrdinalIgnoreCase);
        }
        catch
        {
            return false;
        }
    }
}

/// <summary>
/// Native C# host authentication & failed-PIN escalating lockout guard (SEC-02).
/// WebView2 JS cannot bypass this guard because sensitive actions are rejected in C#.
/// </summary>
public sealed class WindowsSessionGuard
{
    public bool IsUnlocked { get; private set; }
    public int FailedAttempts { get; private set; }
    public long LockoutUntilUtcMs { get; private set; }

    public WindowsSessionGuard(bool securityEnabled)
    {
        IsUnlocked = !securityEnabled;
    }

    public static long ComputeLockoutDurationMs(int consecutiveFailures) => consecutiveFailures switch
    {
        < 5 => 0L,
        5 => 30_000L,
        6 => 60_000L,
        7 => 120_000L,
        8 => 300_000L,
        _ => 900_000L,
    };

    public long GetRemainingLockoutMs(long? nowUtcMs = null)
    {
        var now = nowUtcMs ?? DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
        return LockoutUntilUtcMs > now ? LockoutUntilUtcMs - now : 0L;
    }

    public (bool Valid, long LockoutRemainingSec, string? Error) VerifyAndUnlock(
        string candidatePin,
        string saltHex,
        string expectedHashHex,
        long? nowUtcMs = null)
    {
        var now = nowUtcMs ?? DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
        var rem = GetRemainingLockoutMs(now);
        if (rem > 0)
        {
            var remSec = Math.Max(1L, (rem + 999L) / 1000L);
            return (false, remSec, $"تم تقييد المحاولات مؤقتاً — انتظر {remSec} ثانية");
        }

        var ok = MoriyumiCryptoEngine.VerifyPin(candidatePin, saltHex, expectedHashHex);
        if (ok)
        {
            FailedAttempts = 0;
            LockoutUntilUtcMs = 0L;
            IsUnlocked = true;
            return (true, 0L, null);
        }

        FailedAttempts++;
        var lockMs = ComputeLockoutDurationMs(FailedAttempts);
        LockoutUntilUtcMs = lockMs > 0 ? now + lockMs : 0L;
        var sec = lockMs / 1000L;
        var msg = sec > 0
            ? $"الرمز غير صحيح — تم القفل المؤقت لمدة {sec} ثانية"
            : "الرمز السري غير صحيح";
        return (false, sec, msg);
    }

    public void Lock(bool securityEnabled)
    {
        if (securityEnabled) IsUnlocked = false;
    }

    public void MarkUnlockedAfterAuthChange()
    {
        FailedAttempts = 0;
        LockoutUntilUtcMs = 0L;
        IsUnlocked = true;
    }

    public void RequireAuthorizedForAction(string? action, bool securityEnabled)
    {
        if (!securityEnabled || IsUnlocked) return;
        if (!WindowsHostSecurityPolicy.IsActionAllowedWhileLocked(action))
        {
            throw new UnauthorizedAccessException("الخزنة مقفلة — يرجى إدخال الرمز السري أولاً.");
        }
    }
}
