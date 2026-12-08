using System.Diagnostics;
using System.IO;
using System.Runtime.InteropServices;
using System.Text;
using System.Text.Json;
using System.Windows;
using System.Windows.Interop;
using Microsoft.Web.WebView2.Core;
using Microsoft.Win32;
using Moriyumi.Core;

namespace Moriyumi.Desktop;

public partial class MainWindow : Window
{
    private readonly MoriyumiVaultStore _store = new();
    private MoriyumiVaultDocument _vault;
    private readonly bool _launchInInstallMode;
    private readonly string? _pendingLaunchFilePath;
    private static readonly JsonSerializerOptions JsonOpts = new()
    {
        PropertyNameCaseInsensitive = true,
    };

    [DllImport("dwmapi.dll", PreserveSig = true)]
    private static extern int DwmSetWindowAttribute(IntPtr hwnd, int attr, ref int attrValue, int attrSize);

    public MainWindow()
    {
        var args = Environment.GetCommandLineArgs().Skip(1).ToArray();
        if (args.Any(a => a.Equals("--uninstall-integration", StringComparison.OrdinalIgnoreCase)))
        {
            WindowsPortableIntegrator.RemoveIntegration();
            MessageBox.Show(
                "تمت إزالة اختصارات موريومي وربط ملفات (.mori) من ويندوز بنجاح.\nملاحظاتك وخزنتك لم تُمس وتبقى محفوظة بأمان.",
                "Moriyumi v6.0.0 «ريماي»",
                MessageBoxButton.OK,
                MessageBoxImage.Information);
            Application.Current.Shutdown();
            _vault = new MoriyumiVaultDocument();
            return;
        }

        _launchInInstallMode = args.Any(a => a.Equals("--install", StringComparison.OrdinalIgnoreCase));
        _pendingLaunchFilePath = args.FirstOrDefault(a => !a.StartsWith("--", StringComparison.Ordinal) && File.Exists(a));

        InitializeComponent();
        _vault = _store.Load();
        SourceInitialized += (_, _) => ApplyWindows11DarkChrome();
        Loaded += async (_, _) => await InitializeWebViewAsync();
    }

    private void ApplyWindows11DarkChrome()
    {
        var hwnd = new WindowInteropHelper(this).Handle;
        if (hwnd == IntPtr.Zero) return;
        var dark = 1;
        // DWMWA_USE_IMMERSIVE_DARK_MODE = 20
        _ = DwmSetWindowAttribute(hwnd, 20, ref dark, sizeof(int));
        // DWMWA_CAPTION_COLOR = 35 -> BGR for #070C18
        var captionColor = 0x00180C07;
        _ = DwmSetWindowAttribute(hwnd, 35, ref captionColor, sizeof(int));
    }

    private async Task InitializeWebViewAsync()
    {
        try
        {
            var userDataFolder = Path.Combine(_store.VaultDirectory, "webview2-cache");
            var env = await CoreWebView2Environment.CreateAsync(null, userDataFolder);
            await WebView.EnsureCoreWebView2Async(env);

            var core = WebView.CoreWebView2;
            core.Settings.AreDefaultContextMenusEnabled = true;
            core.Settings.AreDevToolsEnabled = false;
            core.Settings.IsStatusBarEnabled = false;
            core.Settings.IsZoomControlEnabled = false;

            WindowsPortableIntegrator.EnsureWebAssetsPresent(AppContext.BaseDirectory);
            var wwwDir = Path.Combine(AppContext.BaseDirectory, "www");
            core.SetVirtualHostNameToFolderMapping(
                "app.moriyumi.local",
                wwwDir,
                CoreWebView2HostResourceAccessKind.Allow);

            core.SetVirtualHostNameToFolderMapping(
                "media.moriyumi.local",
                _store.MediaDirectory,
                CoreWebView2HostResourceAccessKind.Allow);

            core.WebMessageReceived += OnWebMessageReceived;
            core.Navigate("https://app.moriyumi.local/index.html");
        }
        catch (Exception ex)
        {
            MessageBox.Show(
                $"تعذر تشغيل واجهة WebView2:\n{ex.Message}\n\nتأكد من تثبيت Microsoft Edge WebView2 Runtime.",
                "Moriyumi v6.0.0 «ريماي»",
                MessageBoxButton.OK,
                MessageBoxImage.Error);
        }
    }

    private void OnWebMessageReceived(object? sender, CoreWebView2WebMessageReceivedEventArgs e)
    {
        string? reqId = null;
        try
        {
            using var doc = JsonDocument.Parse(e.WebMessageAsJson);
            var root = doc.RootElement;
            reqId = root.TryGetProperty("id", out var idEl) ? idEl.GetString() : null;
            var action = root.TryGetProperty("action", out var actEl) ? actEl.GetString() : "";
            var payload = root.TryGetProperty("payload", out var pEl) ? pEl : default;

            object? result = action switch
            {
                "loadVault" => BuildVaultSnapshot(),
                "saveVault" => HandleSaveVault(payload),
                "recordWords" => HandleRecordWords(payload),
                "deleteFolder" => HandleDeleteFolder(payload),
                "pickImageForNode" => HandlePickImageForNode(),
                "exportBackup" => HandleExportBackup(payload),
                "importBackup" => HandleImportBackup(payload),
                "exportObsidianZip" => HandleExportObsidianZip(),
                "exportNoteFile" => HandleExportNoteFile(payload),
                "importNoteFile" => HandleImportNoteFile(),
                "openVaultFolder" => HandleOpenVaultFolder(),
                "setPin" => HandleSetPin(payload),
                "verifyPin" => HandleVerifyPin(payload),
                "disablePin" => HandleDisablePin(),
                "getIntegrationStatus" => WindowsPortableIntegrator.GetStatus(_store.IsPortableMode, _store.VaultDirectory),
                "pickInstallFolder" => HandlePickInstallFolder(),
                "installPortable" => HandleInstallPortable(payload),
                "removeIntegration" => HandleRemoveIntegration(),
                "importBackupFromPath" => HandleImportBackupFromPath(payload),
                _ => throw new InvalidOperationException($"Unknown action: {action}"),
            };

            Reply(reqId, ok: true, data: result);
        }
        catch (Exception ex)
        {
            Reply(reqId, ok: false, error: ex.Message);
        }
    }

    private object BuildVaultSnapshot() => new
    {
        vault = _vault,
        milestones = MoriyumiDomainEngines.BuildMilestoneProgress(_vault.Gamification),
        vaultDir = _store.VaultDirectory,
        isPortableMode = _store.IsPortableMode,
        launchInInstallMode = _launchInInstallMode,
        pendingLaunchFile = _pendingLaunchFilePath,
        integration = WindowsPortableIntegrator.GetStatus(_store.IsPortableMode, _store.VaultDirectory),
        release = new
        {
            version = MoriyumiReleaseInfo.VersionName,
            codenameAr = MoriyumiReleaseInfo.CodenameAr,
            codenameEn = MoriyumiReleaseInfo.CodenameEn,
            displayTagAr = MoriyumiReleaseInfo.DisplayTagAr,
            displayTagFull = MoriyumiReleaseInfo.DisplayTagFull,
        },
    };

    private object HandleSaveVault(JsonElement payload)
    {
        var incoming = JsonSerializer.Deserialize<MoriyumiVaultDocument>(payload.GetRawText(), JsonOpts);
        if (incoming != null)
        {
            _vault = incoming;
            _store.Save(_vault);
        }
        return new { saved = true, milestones = MoriyumiDomainEngines.BuildMilestoneProgress(_vault.Gamification) };
    }

    private object HandleRecordWords(JsonElement payload)
    {
        var delta = payload.TryGetProperty("delta", out var d) ? d.GetInt32() : 0;
        var today = DateTime.Now.ToString("yyyy-MM-dd");
        var yesterday = DateTime.Now.AddDays(-1).ToString("yyyy-MM-dd");
        var unlocked = MoriyumiDomainEngines.RecordWritingDelta(_vault.Gamification, delta, today, yesterday);
        _store.Save(_vault);
        return new
        {
            gamification = _vault.Gamification,
            milestones = MoriyumiDomainEngines.BuildMilestoneProgress(_vault.Gamification),
            unlockedMilestone = unlocked,
        };
    }

    private object HandleDeleteFolder(JsonElement payload)
    {
        var folderId = payload.GetProperty("folderId").GetString() ?? "";
        _store.DeleteFolderSafely(_vault, folderId);
        return BuildVaultSnapshot();
    }

    private object HandlePickImageForNode()
    {
        var dlg = new OpenFileDialog
        {
            Title = "اختر صورة لتثبيتها على عقدة الشجرة",
            Filter = "ملفات الصور (*.png;*.jpg;*.jpeg;*.webp)|*.png;*.jpg;*.jpeg;*.webp",
        };
        if (dlg.ShowDialog(this) != true) return new { cancelled = true };

        var ext = Path.GetExtension(dlg.FileName).ToLowerInvariant();
        if (string.IsNullOrWhiteSpace(ext)) ext = ".png";
        var destName = $"node-{Guid.NewGuid():N}{ext}";
        var destPath = Path.Combine(_store.MediaDirectory, destName);
        File.Copy(dlg.FileName, destPath, overwrite: true);
        return new { cancelled = false, uri = $"https://media.moriyumi.local/{destName}" };
    }

    private object HandleExportBackup(JsonElement payload)
    {
        var passphrase = payload.TryGetProperty("passphrase", out var pp) ? pp.GetString() : null;
        var encrypted = !string.IsNullOrWhiteSpace(passphrase);
        var dlg = new SaveFileDialog
        {
            Title = encrypted ? "حفظ نسخة احتياطية مشفّرة (AES-256-GCM)" : "حفظ نسخة احتياطية JSON",
            FileName = $"moriyumi-v6-remai-backup-{DateTime.Now:yyyyMMdd}.{(encrypted ? "mori" : "json")}",
            Filter = encrypted ? "نسخة موريومي مشفّرة (*.mori)|*.mori|JSON (*.json)|*.json" : "JSON (*.json)|*.json",
        };
        if (dlg.ShowDialog(this) != true) return new { cancelled = true };

        var data = _store.ExportBackupString(_vault, passphrase);
        File.WriteAllText(dlg.FileName, data, new UTF8Encoding(false));
        return new { cancelled = false, path = dlg.FileName, encrypted };
    }

    private object HandleImportBackup(JsonElement payload)
    {
        var passphrase = payload.TryGetProperty("passphrase", out var pp) ? pp.GetString() : null;
        var dlg = new OpenFileDialog
        {
            Title = "استعادة نسخة احتياطية من موريومي (أندرويد أو ويندوز)",
            Filter = "نسخ موريومي (*.mori;*.json;*.txt)|*.mori;*.json;*.txt|كل الملفات (*.*)|*.*",
        };
        if (dlg.ShowDialog(this) != true) return new { cancelled = true };

        var raw = File.ReadAllText(dlg.FileName, Encoding.UTF8);
        var bundle = _store.DecodeBackupString(raw, passphrase);

        // Merge cleanly by ID so existing notes aren't accidentally wiped unless replaced
        var notesById = _vault.Notes.ToDictionary(n => n.Id);
        foreach (var n in bundle.Notes) notesById[n.Id] = n;
        _vault.Notes = notesById.Values.OrderByDescending(n => n.UpdatedAtMs).ToList();

        var foldersById = _vault.Folders.ToDictionary(f => f.Id);
        foreach (var f in bundle.Folders) foldersById[f.Id] = f;
        _vault.Folders = foldersById.Values.OrderBy(f => f.CreatedAtMs).ToList();

        var tagsById = _vault.Tags.ToDictionary(t => t.Id);
        foreach (var t in bundle.Tags) tagsById[t.Id] = t;
        _vault.Tags = tagsById.Values.ToList();

        if (bundle.Gamification.TotalWords > _vault.Gamification.TotalWords)
        {
            _vault.Gamification = bundle.Gamification;
        }
        _store.Save(_vault);
        return new { cancelled = false, importedNotes = bundle.Notes.Count, snapshot = BuildVaultSnapshot() };
    }

    private object HandleExportObsidianZip()
    {
        var dlg = new SaveFileDialog
        {
            Title = "تصدير الخزنة كـ Obsidian Markdown (.zip)",
            FileName = $"moriyumi-obsidian-vault-{DateTime.Now:yyyyMMdd}.zip",
            Filter = "ملف مضغوط (*.zip)|*.zip",
        };
        if (dlg.ShowDialog(this) != true) return new { cancelled = true };
        _store.ExportObsidianZip(_vault, dlg.FileName);
        return new { cancelled = false, path = dlg.FileName };
    }

    private object HandleExportNoteFile(JsonElement payload)
    {
        var title = payload.GetProperty("title").GetString() ?? "note";
        var content = payload.GetProperty("content").GetString() ?? "";
        var ext = payload.TryGetProperty("ext", out var e) ? e.GetString() ?? "md" : "md";
        var safeTitle = string.Concat(title.Select(ch => Path.GetInvalidFileNameChars().Contains(ch) ? '_' : ch)).Trim();
        if (string.IsNullOrWhiteSpace(safeTitle)) safeTitle = "moriyumi-note";

        var dlg = new SaveFileDialog
        {
            Title = "تصدير الملاحظة",
            FileName = $"{safeTitle}.{ext}",
            Filter = ext == "txt" ? "ملف نصي (*.txt)|*.txt" : "Markdown (*.md)|*.md",
        };
        if (dlg.ShowDialog(this) != true) return new { cancelled = true };
        File.WriteAllText(dlg.FileName, $"# {title}\n\n{content}", new UTF8Encoding(false));
        return new { cancelled = false, path = dlg.FileName };
    }

    private object HandleImportNoteFile()
    {
        var dlg = new OpenFileDialog
        {
            Title = "استيراد ملف Markdown أو TXT",
            Filter = "ملفات نصية (*.md;*.txt)|*.md;*.txt|كل الملفات (*.*)|*.*",
        };
        if (dlg.ShowDialog(this) != true) return new { cancelled = true };
        var content = File.ReadAllText(dlg.FileName, Encoding.UTF8);
        var title = Path.GetFileNameWithoutExtension(dlg.FileName);
        return new { cancelled = false, title, content };
    }

    private object HandleOpenVaultFolder()
    {
        Process.Start(new ProcessStartInfo
        {
            FileName = "explorer.exe",
            Arguments = $"\"{_store.VaultDirectory}\"",
            UseShellExecute = true,
        });
        return new { opened = true };
    }

    private object HandleSetPin(JsonElement payload)
    {
        var pin = payload.GetProperty("pin").GetString()?.Trim() ?? "";
        if (pin.Length < 4) throw new InvalidOperationException("يجب أن يتكون الرمز السري من 4 خانات على الأقل");
        var salt = MoriyumiCryptoEngine.GenerateSaltHex(16);
        var hash = MoriyumiCryptoEngine.HashPin(pin, salt);
        _vault.Settings.SecurityEnabled = true;
        _vault.Settings.PinSaltHex = salt;
        _vault.Settings.PinHashHex = hash;
        _store.Save(_vault);
        return new { enabled = true };
    }

    private object HandleVerifyPin(JsonElement payload)
    {
        var pin = payload.GetProperty("pin").GetString()?.Trim() ?? "";
        var ok = MoriyumiCryptoEngine.VerifyPin(pin, _vault.Settings.PinSaltHex, _vault.Settings.PinHashHex);
        return new { valid = ok };
    }

    private object HandleDisablePin()
    {
        _vault.Settings.SecurityEnabled = false;
        _vault.Settings.PinSaltHex = "";
        _vault.Settings.PinHashHex = "";
        _store.Save(_vault);
        return new { enabled = false };
    }

    private object HandlePickInstallFolder()
    {
        var dlg = new OpenFolderDialog
        {
            Title = "اختر مجلد تثبيت موريومي البورتابل (أو فلاشة USB)",
            InitialDirectory = WindowsPortableIntegrator.DefaultInstallDir,
        };
        if (dlg.ShowDialog(this) != true) return new { cancelled = true };
        return new { cancelled = false, path = dlg.FolderName };
    }

    private object HandleInstallPortable(JsonElement payload)
    {
        var targetDir = payload.TryGetProperty("targetDir", out var t) ? t.GetString() ?? "" : "";
        var keepPortable = !payload.TryGetProperty("keepDataPortable", out var kp) || kp.GetBoolean();
        var desktop = !payload.TryGetProperty("desktopShortcut", out var ds) || ds.GetBoolean();
        var startMenu = !payload.TryGetProperty("startMenuShortcut", out var sm) || sm.GetBoolean();
        var moriAssoc = !payload.TryGetProperty("registerMori", out var rm) || rm.GetBoolean();

        var status = WindowsPortableIntegrator.InstallPortable(
            new PortableInstallRequest(targetDir, keepPortable, desktop, startMenu, moriAssoc),
            _store.IsPortableMode,
            _store.VaultDirectory);
        return new { installed = true, status };
    }

    private object HandleRemoveIntegration()
    {
        WindowsPortableIntegrator.RemoveIntegration();
        return new { removed = true, status = WindowsPortableIntegrator.GetStatus(_store.IsPortableMode, _store.VaultDirectory) };
    }

    private object HandleImportBackupFromPath(JsonElement payload)
    {
        var path = payload.GetProperty("path").GetString() ?? "";
        var passphrase = payload.TryGetProperty("passphrase", out var pp) ? pp.GetString() : null;
        if (!File.Exists(path)) throw new FileNotFoundException("تعذر العثور على الملف", path);

        var ext = Path.GetExtension(path).ToLowerInvariant();
        if (ext == ".md" || ext == ".txt")
        {
            return new
            {
                kind = "note",
                title = Path.GetFileNameWithoutExtension(path),
                content = File.ReadAllText(path, Encoding.UTF8),
            };
        }

        var raw = File.ReadAllText(path, Encoding.UTF8);
        var bundle = _store.DecodeBackupString(raw, passphrase);
        var notesById = _vault.Notes.ToDictionary(n => n.Id);
        foreach (var n in bundle.Notes) notesById[n.Id] = n;
        _vault.Notes = notesById.Values.OrderByDescending(n => n.UpdatedAtMs).ToList();

        var foldersById = _vault.Folders.ToDictionary(f => f.Id);
        foreach (var f in bundle.Folders) foldersById[f.Id] = f;
        _vault.Folders = foldersById.Values.OrderBy(f => f.CreatedAtMs).ToList();

        _store.Save(_vault);
        return new { kind = "backup", importedNotes = bundle.Notes.Count, snapshot = BuildVaultSnapshot() };
    }

    private void Reply(string? reqId, bool ok, object? data = null, string? error = null)
    {
        var response = JsonSerializer.Serialize(new { id = reqId, ok, data, error });
        Dispatcher.Invoke(() => WebView.CoreWebView2?.PostWebMessageAsJson(response));
    }
}
