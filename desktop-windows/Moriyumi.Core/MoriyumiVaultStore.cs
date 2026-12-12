using System.IO.Compression;
using System.Text;
using System.Text.Json;

namespace Moriyumi.Core;

/// <summary>
/// Crash-safe atomic local Vault Store (%APPDATA%\Moriyumi\vault.json)
/// with Android-compatible MYV2 AES-256-GCM Backup/Restore and Obsidian Markdown ZIP export.
/// </summary>
public sealed class MoriyumiVaultStore
{
    private static readonly JsonSerializerOptions JsonOpts = new()
    {
        WriteIndented = true,
        PropertyNameCaseInsensitive = true,
    };

    public string VaultDirectory { get; }
    public bool IsPortableMode { get; }
    public string VaultFilePath => Path.Combine(VaultDirectory, "vault.json");
    public string BackupFilePath => Path.Combine(VaultDirectory, "vault.json.bak");
    public string MediaDirectory => Path.Combine(VaultDirectory, "media");

    public MoriyumiVaultStore(string? customDirectory = null, string? appBaseDirectory = null)
    {
        if (!string.IsNullOrWhiteSpace(customDirectory))
        {
            VaultDirectory = customDirectory;
            IsPortableMode = false;
        }
        else
        {
            var baseDir = string.IsNullOrWhiteSpace(appBaseDirectory) ? AppContext.BaseDirectory : appBaseDirectory;
            var flagPath = Path.Combine(baseDir, "portable.flag");
            var portableDataDir = Path.Combine(baseDir, "MoriyumiData");
            if (File.Exists(flagPath) || Directory.Exists(portableDataDir))
            {
                VaultDirectory = portableDataDir;
                IsPortableMode = true;
            }
            else
            {
                VaultDirectory = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "Moriyumi");
                IsPortableMode = false;
            }
        }
        Directory.CreateDirectory(VaultDirectory);
        Directory.CreateDirectory(MediaDirectory);
    }

    public MoriyumiVaultDocument Load()
    {
        foreach (var path in new[] { VaultFilePath, BackupFilePath })
        {
            if (!File.Exists(path)) continue;
            try
            {
                var raw = File.ReadAllText(path, Encoding.UTF8);
                var doc = JsonSerializer.Deserialize<MoriyumiVaultDocument>(raw, JsonOpts);
                if (doc != null) return doc;
            }
            catch
            {
                // Fall back cleanly to .bak if primary was interrupted mid-write
            }
        }
        return new MoriyumiVaultDocument();
    }

    public void Save(MoriyumiVaultDocument doc)
    {
        Directory.CreateDirectory(VaultDirectory);
        var json = JsonSerializer.Serialize(doc, JsonOpts);
        var tmpPath = Path.Combine(VaultDirectory, $"vault.{Guid.NewGuid():N}.tmp");
        File.WriteAllText(tmpPath, json, new UTF8Encoding(encoderShouldEmitUTF8Identifier: false));

        if (File.Exists(VaultFilePath))
        {
            File.Copy(VaultFilePath, BackupFilePath, overwrite: true);
        }
        File.Move(tmpPath, VaultFilePath, overwrite: true);
    }

    public void DeleteFolderSafely(MoriyumiVaultDocument doc, string folderId)
    {
        doc.Folders.RemoveAll(f => f.Id == folderId);
        foreach (var note in doc.Notes)
        {
            if (note.FolderId == folderId)
            {
                note.FolderId = null;
            }
        }
        Save(doc);
    }

    public string ExportBackupString(MoriyumiVaultDocument doc, string? passphrase)
    {
        var bundle = new MoriyumiBackupBundle
        {
            Version = 6,
            ExportedAtMs = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds(),
            Notes = doc.Notes,
            Folders = doc.Folders,
            Tags = doc.Tags,
            Diagrams = doc.Diagrams,
            Gamification = doc.Gamification,
        };
        var rawJson = JsonSerializer.Serialize(bundle, JsonOpts);
        return string.IsNullOrWhiteSpace(passphrase)
            ? rawJson
            : MoriyumiCryptoEngine.EncryptAesGcmHex(rawJson, passphrase.Trim());
    }

    private static readonly string[] UnsupportedV7RootProperties =
    [
        "inkNotebooks",
        "flashcards",
        "customPlanets",
    ];

    private static readonly string[] UnsupportedV7NoteProperties =
    [
        "checklistItems",
        "isSecretLocked",
        "planetId",
        "moonId",
        "countryCode",
        "timeCapsuleUnlockAtMs",
        "sourcePdfUri",
        "kanbanStatus",
        "noteKind",
    ];

    public MoriyumiBackupBundle DecodeBackupString(string rawOrEncrypted, string? passphrase)
    {
        var trimmed = rawOrEncrypted.Trim();
        if (trimmed.StartsWith("MYV3:", StringComparison.Ordinal))
        {
            throw new NotSupportedException(
                "هذه النسخة مشفّرة بتنسيق MYV3 / v7 من تطبيق أندرويد الحديث، ونسخة ويندوز الحالية (v6) لا تدعمه بعد لحماية بياناتك من الفقدان الصامت. " +
                "(This MYV3 / v7 Android backup is refused by Windows v6 to prevent silent data loss; full cross-platform support arrives in Stage W.)");
        }
        var plainJson = trimmed.StartsWith("MYV2:", StringComparison.Ordinal)
            ? MoriyumiCryptoEngine.DecryptAesGcmHex(trimmed, passphrase ?? "")
            : trimmed;

        using (var doc = JsonDocument.Parse(plainJson))
        {
            var root = doc.RootElement;
            if (root.ValueKind == JsonValueKind.Object)
            {
                if (root.TryGetProperty("version", out var verEl) && verEl.ValueKind == JsonValueKind.Number && verEl.GetInt32() >= 7)
                {
                    throw new NotSupportedException(
                        "نسخة الاحتياط من الإصدار v7+ تحتوي على بيانات غير مدعومة في نسخة ويندوز v6 (دفاتر الحبر، البطاقات، الكواكب، القفل السري). تم رفض الاستيراد لحماية بياناتك من الضياع. " +
                        "(Android v7+ backup refused by Windows v6 to prevent silent field loss.)");
                }
                foreach (var prop in UnsupportedV7RootProperties)
                {
                    if (root.TryGetProperty(prop, out var el) && el.ValueKind == JsonValueKind.Array && el.GetArrayLength() > 0)
                    {
                        throw new NotSupportedException(
                            $"النسخة الاحتياطية تحتوي على حقول v7 غير مدعومة ({prop}). تم رفض الاستيراد في نسخة ويندوز v6 منعاً لفقدان البيانات. " +
                            $"(Backup contains v7 field '{prop}'; refused by Windows v6 to prevent silent data loss.)");
                    }
                }
                if (root.TryGetProperty("notes", out var notesEl) && notesEl.ValueKind == JsonValueKind.Array)
                {
                    foreach (var noteEl in notesEl.EnumerateArray())
                    {
                        if (noteEl.ValueKind != JsonValueKind.Object) continue;
                        foreach (var np in UnsupportedV7NoteProperties)
                        {
                            if (noteEl.TryGetProperty(np, out var val) && val.ValueKind != JsonValueKind.Null &&
                                !(val.ValueKind == JsonValueKind.Array && val.GetArrayLength() == 0) &&
                                !(val.ValueKind == JsonValueKind.False))
                            {
                                throw new NotSupportedException(
                                    $"تحتوي إحدى الملاحظات على حقل v7 غير مدعوم ({np}). تم رفض الاستيراد في نسخة ويندوز v6 منعاً لفقدان البيانات. " +
                                    $"(Note contains v7 field '{np}'; refused by Windows v6 to prevent silent data loss.)");
                            }
                        }
                    }
                }
            }
        }

        var bundle = JsonSerializer.Deserialize<MoriyumiBackupBundle>(plainJson, JsonOpts);
        return bundle ?? throw new InvalidDataException("ملف النسخة الاحتياطية غير صالح");
    }

    public void ExportObsidianZip(MoriyumiVaultDocument doc, string zipDestinationPath)
    {
        var folderById = doc.Folders.ToDictionary(f => f.Id, f => SanitizeFileName(f.Name));
        var usedPaths = new HashSet<string>(StringComparer.OrdinalIgnoreCase);

        using var fs = new FileStream(zipDestinationPath, FileMode.Create, FileAccess.Write);
        using var zip = new ZipArchive(fs, ZipArchiveMode.Create, leaveOpen: false, Encoding.UTF8);

        foreach (var note in doc.Notes.Where(n => !n.IsTrashed))
        {
            var title = SanitizeFileName(MoriyumiDomainEngines.DeriveDisplayTitle(note.Title, note.contentOrEmpty()));
            var folderPrefix = note.FolderId != null && folderById.TryGetValue(note.FolderId, out var fn) ? $"{fn}/" : "";
            var entryName = $"{folderPrefix}{title}.md";
            var suffix = 2;
            while (!usedPaths.Add(entryName))
            {
                entryName = $"{folderPrefix}{title} ({suffix++}).md";
            }

            var entry = zip.CreateEntry(entryName, CompressionLevel.Optimal);
            using var writer = new StreamWriter(entry.Open(), new UTF8Encoding(false));
            writer.WriteLine("---");
            writer.WriteLine($"title: \"{MoriyumiDomainEngines.DeriveDisplayTitle(note.Title, note.Content).Replace("\"", "\\\"")}\"");
            writer.WriteLine($"moriyumi_id: \"{note.Id}\"");
            writer.WriteLine($"updated_ms: {note.UpdatedAtMs}");
            writer.WriteLine("---");
            writer.WriteLine();
            writer.Write(note.Content ?? "");
        }
    }

    private static string SanitizeFileName(string raw)
    {
        var invalid = Path.GetInvalidFileNameChars();
        var sb = new StringBuilder(raw.Length);
        foreach (var ch in raw.Trim())
        {
            sb.Append(invalid.Contains(ch) ? '_' : ch);
        }
        var clean = sb.ToString().Trim();
        return string.IsNullOrWhiteSpace(clean) ? "note" : clean;
    }
}

internal static class NoteContentExtensions
{
    public static string contentOrEmpty(this NoteItem note) => note.Content ?? "";
}
