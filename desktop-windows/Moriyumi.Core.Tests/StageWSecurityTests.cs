using Moriyumi.Core;
using Xunit;

namespace Moriyumi.Core.Tests;

/// <summary>
/// Stage W Security Regression Suite (SEC-01 WebView2 bridge, SEC-02 native session guard,
/// SEC-08 DPAPI at-rest encryption + MYV3 AAD tamper resistance).
/// </summary>
public sealed class StageWSecurityTests
{
    [Fact]
    public void Sec01_MessageOriginNavigationAndLaunchPathAreStrictlyConfined()
    {
        // Origin validation
        Assert.True(WindowsHostSecurityPolicy.IsAllowedMessageSource("https://app.moriyumi.local/index.html"));
        Assert.True(WindowsHostSecurityPolicy.IsAllowedMessageSource("https://app.moriyumi.local/"));
        Assert.False(WindowsHostSecurityPolicy.IsAllowedMessageSource("http://app.moriyumi.local/index.html"));
        Assert.False(WindowsHostSecurityPolicy.IsAllowedMessageSource("https://app.moriyumi.local:8443/index.html"));
        Assert.False(WindowsHostSecurityPolicy.IsAllowedMessageSource("https://evil.example/app.moriyumi.local"));
        Assert.False(WindowsHostSecurityPolicy.IsAllowedMessageSource("file:///C:/Windows/win.ini"));
        Assert.False(WindowsHostSecurityPolicy.IsAllowedMessageSource(""));

        // Navigation confinement
        Assert.Equal(NavigationDecision.AllowInternal, WindowsHostSecurityPolicy.ClassifyNavigation("https://app.moriyumi.local/index.html"));
        Assert.Equal(NavigationDecision.OpenExternalBrowser, WindowsHostSecurityPolicy.ClassifyNavigation("https://github.com/Moryjin/Moriyumi"));
        Assert.Equal(NavigationDecision.Block, WindowsHostSecurityPolicy.ClassifyNavigation("file:///C:/Users/secret.txt"));
        Assert.Equal(NavigationDecision.Block, WindowsHostSecurityPolicy.ClassifyNavigation("javascript:alert(1)"));
        Assert.Equal(NavigationDecision.Block, WindowsHostSecurityPolicy.ClassifyNavigation("data:text/html,<h1>pwn</h1>"));

        // Arbitrary path read blocked unless matching pending OS launch file
        var launchFile = Path.Combine(Path.GetTempPath(), "sample.mori");
        Assert.True(WindowsHostSecurityPolicy.IsAllowedLaunchImportPath(launchFile, launchFile));
        Assert.False(WindowsHostSecurityPolicy.IsAllowedLaunchImportPath(@"C:\Windows\win.ini", launchFile));
        Assert.False(WindowsHostSecurityPolicy.IsAllowedLaunchImportPath(launchFile, null));
    }

    [Fact]
    public void Sec02_NativeSessionGuardBlocksSensitiveActionsAndEnforcesEscalatingLockout()
    {
        var salt = MoriyumiCryptoEngine.GenerateSaltHex(16);
        var hash = MoriyumiCryptoEngine.HashPin("258099", salt);
        Assert.StartsWith("v3:600000:", hash);

        var guard = new WindowsSessionGuard(securityEnabled: true);
        Assert.False(guard.IsUnlocked);

        // Sensitive actions MUST be rejected in C# while locked
        foreach (var blocked in new[] { "saveVault", "disablePin", "setPin", "exportBackup", "importBackup", "installPortable", "openVaultFolder", "importBackupFromPath" })
        {
            Assert.Throws<UnauthorizedAccessException>(() => guard.RequireAuthorizedForAction(blocked, securityEnabled: true));
        }
        // Only unlock/bootstrap actions allowed while locked
        guard.RequireAuthorizedForAction("loadVault", securityEnabled: true);
        guard.RequireAuthorizedForAction("verifyPin", securityEnabled: true);

        // 5 consecutive failures trigger 30s lockout
        long t = 1_000_000L;
        for (int i = 1; i <= 4; i++)
        {
            var res = guard.VerifyAndUnlock("000000", salt, hash, t);
            Assert.False(res.Valid);
            Assert.Equal(0L, res.LockoutRemainingSec);
        }
        var fifth = guard.VerifyAndUnlock("000000", salt, hash, t);
        Assert.False(fifth.Valid);
        Assert.Equal(30L, fifth.LockoutRemainingSec);

        // Even correct PIN is refused during lockout window
        var duringLockout = guard.VerifyAndUnlock("258099", salt, hash, t + 5_000L);
        Assert.False(duringLockout.Valid);
        Assert.True(duringLockout.LockoutRemainingSec > 0);
        Assert.False(guard.IsUnlocked);

        // After lockout expires, correct PIN unlocks session
        var unlocked = guard.VerifyAndUnlock("258099", salt, hash, t + 31_000L);
        Assert.True(unlocked.Valid);
        Assert.True(guard.IsUnlocked);
        guard.RequireAuthorizedForAction("saveVault", securityEnabled: true);
    }

    [Fact]
    public void Sec08_StandardModeEncryptsVaultWithDpapiAndReadsLegacyPlaintextTransparently()
    {
        if (!WindowsDpapiProtector.IsSupported) return;

        var tmpDir = Path.Combine(Path.GetTempPath(), $"vaelith-dpapi-{Guid.NewGuid():N}");
        try
        {
            var store = new MoriyumiVaultStore(tmpDir);
            Assert.False(store.IsPortableMode);

            // 1) Transparent read of legacy plaintext vault.json (zero data loss on upgrade!)
            const string legacySentinel = "LEGACY_MIGRATION_NOTE_9876";
            File.WriteAllText(store.VaultFilePath, $$"""
                {
                  "version": 6,
                  "notes": [{ "id": "legacy-1", "title": "{{legacySentinel}}", "content": "ok" }]
                }
                """);
            var migrated = store.Load();
            Assert.Single(migrated.Notes);
            Assert.Equal(legacySentinel, migrated.Notes[0].Title);

            // 2) Save encrypts with Windows DPAPI (no plaintext sentinel on disk!)
            const string secretSentinel = "DPAPI_CONFIDENTIAL_TOKEN_4242";
            migrated.Notes.Add(new NoteItem { Id = "n-dpapi", Title = secretSentinel, Content = "private body" });
            store.Save(migrated);

            var rawDisk = File.ReadAllText(store.VaultFilePath);
            Assert.StartsWith(WindowsDpapiProtector.EnvelopePrefix, rawDisk);
            Assert.DoesNotContain(secretSentinel, rawDisk);
            Assert.DoesNotContain("private body", rawDisk);

            // 3) Reload transparently decrypts DPAPI back to exact notes
            var reloaded = store.Load();
            Assert.Equal(2, reloaded.Notes.Count);
            Assert.Contains(reloaded.Notes, n => n.Title == secretSentinel);
        }
        finally
        {
            if (Directory.Exists(tmpDir)) Directory.Delete(tmpDir, recursive: true);
        }
    }

    [Fact]
    public void CryptoEngineRejectsTamperedMyv3AadAndOutOfRangeIterations()
    {
        var env = MoriyumiCryptoEngine.EncryptAesGcmHex("""{"notes":[]}""", "Strong#Pass2026");
        var parts = env.Split(':');
        Assert.Equal(5, parts.Length);

        // Tampered iteration header (AAD mismatch)
        var tamperedAad = string.Join(':', "MYV3", "600001", parts[2], parts[3], parts[4]);
        Assert.ThrowsAny<Exception>(() => MoriyumiCryptoEngine.DecryptAesGcmHex(tamperedAad, "Strong#Pass2026"));

        // Iteration downgrade / CPU DoS bounds
        var lowIter = string.Join(':', "MYV3", "10", parts[2], parts[3], parts[4]);
        Assert.ThrowsAny<Exception>(() => MoriyumiCryptoEngine.DecryptAesGcmHex(lowIter, "Strong#Pass2026"));

        var highIter = string.Join(':', "MYV3", "99000000", parts[2], parts[3], parts[4]);
        Assert.ThrowsAny<Exception>(() => MoriyumiCryptoEngine.DecryptAesGcmHex(highIter, "Strong#Pass2026"));
    }
}
