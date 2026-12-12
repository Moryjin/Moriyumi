using System.IO.Compression;
using Moriyumi.Core;
using Xunit;

namespace Moriyumi.Core.Tests;

public sealed class CoreEngineTests
{
    [Fact]
    public void CryptoEngineRoundTripsMyv2AesGcmEnvelopeAndVerifiesPin()
    {
        var salt = MoriyumiCryptoEngine.GenerateSaltHex(16);
        var hash = MoriyumiCryptoEngine.HashPin("2580", salt);
        Assert.True(MoriyumiCryptoEngine.VerifyPin("2580", salt, hash));
        Assert.False(MoriyumiCryptoEngine.VerifyPin("9999", salt, hash));

        const string secretText = "ملاحظة عربية سرية داخل خزنة موريومي v6.0.0 «ريماي»";
        var envelope = MoriyumiCryptoEngine.EncryptAesGcmHex(secretText, "RemaiStrongPass!");
        Assert.StartsWith("MYV2:", envelope);
        Assert.Equal(4, envelope.Split(':').Length);

        var decrypted = MoriyumiCryptoEngine.DecryptAesGcmHex(envelope, "RemaiStrongPass!");
        Assert.Equal(secretText, decrypted);
        Assert.ThrowsAny<Exception>(() => MoriyumiCryptoEngine.DecryptAesGcmHex(envelope, "WrongPass"));
    }

    [Fact]
    public void CalmMilestonesUnlockAtRealThresholdsWithoutPer40WordSpam()
    {
        var gam = new GamificationState { TotalWords = 80, CurrentStreak = 2, LongestStreak = 2, LastActiveDate = "2026-12-07" };
        var crossed = MoriyumiDomainEngines.RecordWritingDelta(gam, 25, "2026-12-08", "2026-12-07");
        Assert.NotNull(crossed);
        Assert.Equal("ms_words_100", crossed!.Id);
        Assert.Equal(1, gam.UnseenAchievementsCount);

        // Next 50 words (105 -> 155) must NOT trigger spam!
        var burst = MoriyumiDomainEngines.RecordWritingDelta(gam, 50, "2026-12-08", "2026-12-07");
        Assert.Null(burst);
        Assert.Equal(1, gam.UnseenAchievementsCount);
    }

    [Fact]
    public void VaultStoreSavesAtomicallyDeletesFolderSafelyAndExportsEncryptedBackupAndZip()
    {
        var tmpDir = Path.Combine(Path.GetTempPath(), $"moriyumi-test-{Guid.NewGuid():N}");
        try
        {
            var store = new MoriyumiVaultStore(tmpDir);
            var doc = new MoriyumiVaultDocument();
            doc.Folders.Add(new FolderItem { Id = "f1", Name = "الرواية", ColorHex = "#7BE3FF" });
            doc.Notes.Add(new NoteItem
            {
                Id = "n1",
                Title = "الفصل الأول",
                Content = "نص عربي غني داخل الفصل الأول في خزنة موريومي",
                FolderId = "f1",
                TreeId = "n1",
                TreeVisualStyle = "INVERTED_PYRAMID",
                TreeNodePosX = 0.5f,
                TreeNodePosY = 0.7f,
            });
            store.Save(doc);

            var reloaded = store.Load();
            Assert.Single(reloaded.Notes);
            Assert.Equal("INVERTED_PYRAMID", reloaded.Notes[0].TreeVisualStyle);

            // Safe folder delete preserves note in All (FolderId = null)
            store.DeleteFolderSafely(reloaded, "f1");
            Assert.Empty(reloaded.Folders);
            Assert.Single(reloaded.Notes);
            Assert.Null(reloaded.Notes[0].FolderId);

            // Encrypted backup round-trip (MYV2 Android-compatible)
            var enc = store.ExportBackupString(reloaded, "moryjin-pass");
            Assert.StartsWith("MYV2:", enc);
            var decoded = store.DecodeBackupString(enc, "moryjin-pass");
            Assert.Single(decoded.Notes);
            Assert.Equal("الفصل الأول", decoded.Notes[0].Title);

            // Obsidian ZIP export
            var zipPath = Path.Combine(tmpDir, "vault.zip");
            store.ExportObsidianZip(reloaded, zipPath);
            using var zip = ZipFile.OpenRead(zipPath);
            Assert.Contains(zip.Entries, e => e.FullName.EndsWith(".md"));
        }
        finally
        {
            if (Directory.Exists(tmpDir)) Directory.Delete(tmpDir, recursive: true);
        }
    }

    [Fact]
    public void VaultStoreAutoDetectsPortableFlagAndIsolatesVaultInsideMoriyumiData()
    {
        var appDir = Path.Combine(Path.GetTempPath(), $"moriyumi-portable-{Guid.NewGuid():N}");
        try
        {
            Directory.CreateDirectory(appDir);
            File.WriteAllText(Path.Combine(appDir, "portable.flag"), "portable");

            var store = new MoriyumiVaultStore(customDirectory: null, appBaseDirectory: appDir);
            Assert.True(store.IsPortableMode);
            Assert.Equal(Path.Combine(appDir, "MoriyumiData"), store.VaultDirectory);
            Assert.True(Directory.Exists(store.MediaDirectory));
        }
        finally
        {
            if (Directory.Exists(appDir)) Directory.Delete(appDir, recursive: true);
        }
    }

    [Fact]
    public void Data01_DecodeBackupRefusesV7BackupsAndMyv3EnvelopesWithClearError()
    {
        var tmpDir = Path.Combine(Path.GetTempPath(), $"moriyumi-v7-guard-{Guid.NewGuid():N}");
        try
        {
            var store = new MoriyumiVaultStore(tmpDir);
            var v7Json = """
                {
                  "version": 7,
                  "notes": [{ "id": "n1", "title": "Secret", "isSecretLocked": true, "planetId": "mars" }],
                  "inkNotebooks": [{ "id": "ink1" }],
                  "flashcards": [{ "id": "fc1" }],
                  "customPlanets": [{ "id": "p1" }]
                }
                """;
            var ex1 = Assert.Throws<NotSupportedException>(() => store.DecodeBackupString(v7Json, null));
            Assert.Contains("v7", ex1.Message, StringComparison.OrdinalIgnoreCase);

            var v6WithV7FieldsJson = """
                {
                  "version": 6,
                  "notes": [{ "id": "n1", "title": "Check", "checklistItems": [{ "text": "a", "isDone": true }] }],
                  "flashcards": [{ "id": "fc1" }]
                }
                """;
            Assert.Throws<NotSupportedException>(() => store.DecodeBackupString(v6WithV7FieldsJson, null));

            var myv3Envelope = "MYV3:600000:00112233445566778899aabbccddeeff:00112233445566778899aabb:00112233445566778899aabbccddeeff";
            var ex3 = Assert.Throws<NotSupportedException>(() => store.DecodeBackupString(myv3Envelope, "pass"));
            Assert.Contains("MYV3", ex3.Message, StringComparison.OrdinalIgnoreCase);
        }
        finally
        {
            if (Directory.Exists(tmpDir)) Directory.Delete(tmpDir, recursive: true);
        }
    }
}
