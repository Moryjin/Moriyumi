using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Text;
using Microsoft.Win32;

namespace Moriyumi.Desktop;

public sealed record WindowsIntegrationStatus(
    bool IsPortableMode,
    string AppDirectory,
    string VaultDirectory,
    string DefaultInstallDirectory,
    bool HasDesktopShortcut,
    bool HasStartMenuShortcut,
    bool HasMoriFileAssociation);

public sealed record PortableInstallRequest(
    string TargetDirectory,
    bool KeepDataPortable,
    bool CreateDesktopShortcut,
    bool CreateStartMenuShortcut,
    bool RegisterMoriExtension);

public sealed record SetupInstallRequest(
    string TargetDirectory,
    bool IsPortableMode,
    bool CreateDesktopShortcut,
    bool CreateStartMenuShortcut,
    bool RegisterMoriExtension);

public sealed record SetupInstallResult(
    string TargetDirectory,
    string InstalledExePath,
    string VaultDirectory,
    bool IsPortableMode,
    bool RegisteredInAppsAndFeatures);

/// <summary>
/// Zero-Admin (HKCU-only) Installer, Uninstaller &amp; Windows Shell Integrator for Moriyumi v6.0.0 «ريماي».
/// Powers both the Mori Glass Setup Wizard (Standard Setup + Portable Install) and in-app Portable Integration:
/// extracts embedded web assets, creates Desktop &amp; Start Menu shortcuts, registers .mori backups,
/// and registers/unregisters Windows Installed Apps (HKCU Uninstall) without requiring UAC elevation.
/// </summary>
public static class WindowsPortableIntegrator
{
    private const string ProgId = "Moriyumi.EncryptedVault";
    private const string ShortcutFileName = "Moriyumi.lnk";
    private const string UninstallShortcutFileName = "Uninstall Moriyumi.lnk";
    private const string UninstallRegPath = @"Software\Microsoft\Windows\CurrentVersion\Uninstall\Moriyumi";

    private static readonly (string ResourceName, string RelativePath)[] EmbeddedWebResources =
    [
        ("Moriyumi.Desktop.www.index.html", "index.html"),
        ("Moriyumi.Desktop.www.styles.css", "styles.css"),
        ("Moriyumi.Desktop.www.app.js", "app.js"),
        ("Moriyumi.Desktop.www.js.core.js", Path.Combine("js", "core.js")),
        ("Moriyumi.Desktop.www.js.notes-workspace.js", Path.Combine("js", "notes-workspace.js")),
        ("Moriyumi.Desktop.www.js.forest-studio.js", Path.Combine("js", "forest-studio.js")),
        ("Moriyumi.Desktop.www.js.planet-and-tools.js", Path.Combine("js", "planet-and-tools.js")),
    ];

    public static string DefaultInstallDir =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Programs", "Moriyumi");

    public static string DefaultStandardVaultDir =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "Moriyumi");

    private static string DesktopShortcutPath =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory), ShortcutFileName);

    private static string StartMenuFolderPath =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), "Moriyumi");

    private static string StartMenuShortcutPath =>
        Path.Combine(StartMenuFolderPath, ShortcutFileName);

    private static string StartMenuUninstallShortcutPath =>
        Path.Combine(StartMenuFolderPath, UninstallShortcutFileName);

    public static string? GetRegisteredInstallLocation()
    {
        try
        {
            using var key = Registry.CurrentUser.OpenSubKey(UninstallRegPath);
            var loc = key?.GetValue("InstallLocation") as string;
            return string.IsNullOrWhiteSpace(loc) ? null : loc;
        }
        catch
        {
            return null;
        }
    }

    public static void EnsureWebAssetsPresent(string appDir)
    {
        var wwwDir = Path.Combine(appDir, "www");
        if (EmbeddedWebResources.All(r => File.Exists(Path.Combine(wwwDir, r.RelativePath))))
        {
            return;
        }
        ExtractEmbeddedWebAssets(appDir);
    }

    public static void ExtractEmbeddedWebAssets(string targetDir)
    {
        var wwwDir = Path.Combine(targetDir, "www");
        Directory.CreateDirectory(wwwDir);
        var asm = Assembly.GetExecutingAssembly();
        foreach (var (resName, fileName) in EmbeddedWebResources)
        {
            using var stream = asm.GetManifestResourceStream(resName);
            if (stream == null) continue;
            var outPath = Path.Combine(wwwDir, fileName);
            var parent = Path.GetDirectoryName(outPath);
            if (!string.IsNullOrEmpty(parent))
            {
                Directory.CreateDirectory(parent);
            }
            using var fs = new FileStream(outPath, FileMode.Create, FileAccess.Write, FileShare.None);
            stream.CopyTo(fs);
        }
    }

    public static WindowsIntegrationStatus GetStatus(bool isPortableMode, string vaultDirectory)
    {
        var hasAssoc = false;
        try
        {
            using var extKey = Registry.CurrentUser.OpenSubKey(@"Software\Classes\.mori");
            hasAssoc = string.Equals(extKey?.GetValue("") as string, ProgId, StringComparison.OrdinalIgnoreCase);
        }
        catch
        {
            hasAssoc = false;
        }

        return new WindowsIntegrationStatus(
            IsPortableMode: isPortableMode,
            AppDirectory: AppContext.BaseDirectory.TrimEnd(Path.DirectorySeparatorChar),
            VaultDirectory: vaultDirectory,
            DefaultInstallDirectory: DefaultInstallDir,
            HasDesktopShortcut: File.Exists(DesktopShortcutPath),
            HasStartMenuShortcut: File.Exists(StartMenuShortcutPath),
            HasMoriFileAssociation: hasAssoc);
    }

    public static SetupInstallResult InstallSetup(
        SetupInstallRequest req,
        IProgress<(int Percent, string Message)>? progress = null)
    {
        progress?.Report((8, "تجهيز مجلد التثبيت والتحقق من الأذونات..."));
        var targetDir = Path.GetFullPath(string.IsNullOrWhiteSpace(req.TargetDirectory) ? DefaultInstallDir : req.TargetDirectory)
            .TrimEnd(Path.DirectorySeparatorChar);
        Directory.CreateDirectory(targetDir);

        var currentExe = Environment.ProcessPath;
        if (string.IsNullOrWhiteSpace(currentExe) || !File.Exists(currentExe))
        {
            throw new InvalidOperationException("تعذر تحديد مسار ملف المثبّت التنفيذي.");
        }

        var targetExe = Path.Combine(targetDir, "Moriyumi.exe");
        var sameExe = string.Equals(Path.GetFullPath(currentExe), Path.GetFullPath(targetExe), StringComparison.OrdinalIgnoreCase);

        progress?.Report((22, "التحقق من عدم وجود نسخة مفتوحة من Moriyumi في المسار..."));
        if (!sameExe)
        {
            TryStopRunningTargetInstance(targetExe);
        }

        progress?.Report((42, "تثبيت محرك Moriyumi v6.0.0 «ريماي» المستقل (x64)..."));
        if (!sameExe)
        {
            File.Copy(currentExe, targetExe, overwrite: true);
        }

        progress?.Report((60, "استخراج أصول واجهة موري غلاس (Mori Glass UI)..."));
        var sourceWww = Path.Combine(AppContext.BaseDirectory, "www");
        if (Directory.Exists(sourceWww) &&
            !string.Equals(Path.GetFullPath(sourceWww), Path.GetFullPath(Path.Combine(targetDir, "www")), StringComparison.OrdinalIgnoreCase))
        {
            CopyDirectoryRecursive(sourceWww, Path.Combine(targetDir, "www"));
        }
        else
        {
            ExtractEmbeddedWebAssets(targetDir);
        }

        progress?.Report((72, req.IsPortableMode
            ? "تفعيل الوضع المحمول وإنشاء portable.flag و MoriyumiData..."
            : "تهيئة وضع التثبيت القياسي وحماية الخزنة في AppData..."));

        var flagPath = Path.Combine(targetDir, "portable.flag");
        string effectiveVault;
        if (req.IsPortableMode)
        {
            File.WriteAllText(flagPath, "Moriyumi v6.0.0 Remai Portable Mode — Vault stored in ./MoriyumiData\n", new UTF8Encoding(false));
            effectiveVault = Path.Combine(targetDir, "MoriyumiData");
            Directory.CreateDirectory(effectiveVault);
            WriteHelperScripts(targetDir);
        }
        else
        {
            if (File.Exists(flagPath)) File.Delete(flagPath);
            effectiveVault = DefaultStandardVaultDir;
            Directory.CreateDirectory(effectiveVault);
        }

        progress?.Report((84, "إنشاء اختصارات ويندوز (سطح المكتب وقائمة ابدأ)..."));
        if (req.CreateDesktopShortcut)
        {
            CreateShortcut(DesktopShortcutPath, targetExe, targetDir, "", "Moriyumi v6.0.0 «ريماي» — خزنة العقل الثاني");
        }
        else if (File.Exists(DesktopShortcutPath))
        {
            File.Delete(DesktopShortcutPath);
        }

        if (req.CreateStartMenuShortcut)
        {
            Directory.CreateDirectory(StartMenuFolderPath);
            CreateShortcut(StartMenuShortcutPath, targetExe, targetDir, "", "Moriyumi v6.0.0 «ريماي» — خزنة العقل الثاني");
            if (!req.IsPortableMode)
            {
                CreateShortcut(StartMenuUninstallShortcutPath, targetExe, targetDir, "--uninstall-setup", "إلغاء تثبيت Moriyumi v6.0.0 «ريماي»");
            }
            else if (File.Exists(StartMenuUninstallShortcutPath))
            {
                File.Delete(StartMenuUninstallShortcutPath);
            }
        }
        else if (Directory.Exists(StartMenuFolderPath))
        {
            Directory.Delete(StartMenuFolderPath, recursive: true);
        }

        progress?.Report((92, req.RegisterMoriExtension
            ? "ربط ملفات النسخ الاحتياطي المشفّرة (.mori) بـ Moriyumi..."
            : "إكمال إعدادات التكامل..."));
        if (req.RegisterMoriExtension)
        {
            RegisterMoriFileAssociation(targetExe);
        }
        else
        {
            UnregisterMoriFileAssociation();
        }

        var registeredApps = false;
        if (!req.IsPortableMode)
        {
            progress?.Report((97, "تسجيل Moriyumi في إعدادات ويندوز (التطبيقات المثبّتة)..."));
            RegisterWindowsUninstallEntry(targetDir, targetExe);
            registeredApps = true;
        }
        else
        {
            UnregisterWindowsUninstallEntry();
        }

        progress?.Report((100, "اكتمل تثبيت Moriyumi v6.0.0 «ريماي» بنجاح!"));
        return new SetupInstallResult(
            TargetDirectory: targetDir,
            InstalledExePath: targetExe,
            VaultDirectory: effectiveVault,
            IsPortableMode: req.IsPortableMode,
            RegisteredInAppsAndFeatures: registeredApps);
    }

    public static void UninstallSetup(string installDir, bool deleteVaultData)
    {
        RemoveIntegration();
        UnregisterWindowsUninstallEntry();

        if (deleteVaultData)
        {
            try
            {
                if (Directory.Exists(DefaultStandardVaultDir))
                {
                    Directory.Delete(DefaultStandardVaultDir, recursive: true);
                }
            }
            catch { }
        }

        if (!string.IsNullOrWhiteSpace(installDir) && Directory.Exists(installDir))
        {
            var normalizedInstall = Path.GetFullPath(installDir).TrimEnd(Path.DirectorySeparatorChar);
            // Safety guard: never schedule deletion of root drive or generic user profile folders
            var isSafeTarget =
                normalizedInstall.EndsWith("Moriyumi", StringComparison.OrdinalIgnoreCase) ||
                File.Exists(Path.Combine(normalizedInstall, "Moriyumi.exe"));

            if (isSafeTarget)
            {
                SchedulePostExitDirectoryCleanup(normalizedInstall);
            }
        }
    }

    public static WindowsIntegrationStatus InstallPortable(PortableInstallRequest req, bool currentPortableMode, string currentVaultDir)
    {
        var sourceDir = Path.GetFullPath(AppContext.BaseDirectory).TrimEnd(Path.DirectorySeparatorChar);
        var targetDir = Path.GetFullPath(string.IsNullOrWhiteSpace(req.TargetDirectory) ? DefaultInstallDir : req.TargetDirectory)
            .TrimEnd(Path.DirectorySeparatorChar);
        Directory.CreateDirectory(targetDir);

        var sameDir = string.Equals(sourceDir, targetDir, StringComparison.OrdinalIgnoreCase);
        if (!sameDir)
        {
            CopyPortableAppFiles(sourceDir, targetDir);
        }

        EnsureWebAssetsPresent(targetDir);

        var flagPath = Path.Combine(targetDir, "portable.flag");
        if (req.KeepDataPortable)
        {
            File.WriteAllText(flagPath, "Moriyumi v6.0.0 Remai Portable Mode — Vault stored in ./MoriyumiData\n", new UTF8Encoding(false));
            Directory.CreateDirectory(Path.Combine(targetDir, "MoriyumiData"));
        }
        else if (File.Exists(flagPath))
        {
            File.Delete(flagPath);
        }

        var targetExe = Path.Combine(targetDir, "Moriyumi.exe");
        if (!File.Exists(targetExe))
        {
            targetExe = Environment.ProcessPath ?? Path.Combine(sourceDir, "Moriyumi.exe");
        }

        WriteHelperScripts(targetDir);

        if (req.CreateDesktopShortcut)
        {
            CreateShortcut(DesktopShortcutPath, targetExe, targetDir, "", "Moriyumi v6.0.0 «ريماي» — خزنة العقل الثاني");
        }
        else if (File.Exists(DesktopShortcutPath))
        {
            File.Delete(DesktopShortcutPath);
        }

        if (req.CreateStartMenuShortcut)
        {
            Directory.CreateDirectory(StartMenuFolderPath);
            CreateShortcut(StartMenuShortcutPath, targetExe, targetDir, "", "Moriyumi v6.0.0 «ريماي» — خزنة العقل الثاني");
        }
        else if (Directory.Exists(StartMenuFolderPath))
        {
            Directory.Delete(StartMenuFolderPath, recursive: true);
        }

        if (req.RegisterMoriExtension)
        {
            RegisterMoriFileAssociation(targetExe);
        }
        else
        {
            UnregisterMoriFileAssociation();
        }

        var effectiveVault = req.KeepDataPortable
            ? Path.Combine(targetDir, "MoriyumiData")
            : currentVaultDir;
        return GetStatus(req.KeepDataPortable || currentPortableMode, effectiveVault);
    }

    public static void RemoveIntegration()
    {
        try { if (File.Exists(DesktopShortcutPath)) File.Delete(DesktopShortcutPath); } catch { }
        try { if (Directory.Exists(StartMenuFolderPath)) Directory.Delete(StartMenuFolderPath, recursive: true); } catch { }
        UnregisterMoriFileAssociation();
    }

    private static void TryStopRunningTargetInstance(string targetExe)
    {
        var myPid = Environment.ProcessId;
        var fullTarget = Path.GetFullPath(targetExe);
        foreach (var proc in Process.GetProcessesByName("Moriyumi"))
        {
            try
            {
                if (proc.Id == myPid) continue;
                var procPath = proc.MainModule?.FileName;
                if (procPath != null && string.Equals(Path.GetFullPath(procPath), fullTarget, StringComparison.OrdinalIgnoreCase))
                {
                    proc.CloseMainWindow();
                    if (!proc.WaitForExit(2500))
                    {
                        proc.Kill(entireProcessTree: true);
                        proc.WaitForExit(2000);
                    }
                }
            }
            catch { }
            finally
            {
                proc.Dispose();
            }
        }
    }

    private static void RegisterWindowsUninstallEntry(string installDir, string targetExe)
    {
        var sizeKb = 72000;
        try
        {
            if (File.Exists(targetExe))
            {
                sizeKb = (int)Math.Max(1024, new FileInfo(targetExe).Length / 1024);
            }
        }
        catch { }

        using var key = Registry.CurrentUser.CreateSubKey(UninstallRegPath);
        key.SetValue("DisplayName", "VÆLITH 1.0.0 «رين» (Ren)");
        key.SetValue("DisplayVersion", "1.0.0");
        key.SetValue("Publisher", "Moryjin");
        key.SetValue("InstallLocation", installDir);
        key.SetValue("InstallDate", DateTime.Now.ToString("yyyyMMdd"));
        key.SetValue("DisplayIcon", $"\"{targetExe}\",0");
        key.SetValue("UninstallString", $"\"{targetExe}\" --uninstall-setup");
        key.SetValue("QuietUninstallString", $"\"{targetExe}\" --uninstall-integration");
        key.SetValue("URLInfoAbout", "https://moryjin.github.io/Vaelith/");
        key.SetValue("HelpLink", "https://github.com/Moryjin/Vaelith/releases/latest");
        key.SetValue("EstimatedSize", sizeKb, RegistryValueKind.DWord);
        key.SetValue("NoModify", 1, RegistryValueKind.DWord);
        key.SetValue("NoRepair", 1, RegistryValueKind.DWord);
    }

    private static void UnregisterWindowsUninstallEntry()
    {
        try { Registry.CurrentUser.DeleteSubKeyTree(UninstallRegPath, throwOnMissingSubKey: false); } catch { }
    }

    private static void SchedulePostExitDirectoryCleanup(string dirPath)
    {
        try
        {
            var escaped = dirPath.Replace("\"", "");
            var psi = new ProcessStartInfo
            {
                FileName = "cmd.exe",
                Arguments = $"/c ping 127.0.0.1 -n 3 >nul & rmdir /s /q \"{escaped}\"",
                WindowStyle = ProcessWindowStyle.Hidden,
                CreateNoWindow = true,
                UseShellExecute = false,
            };
            Process.Start(psi);
        }
        catch { }
    }

    private static void CopyPortableAppFiles(string sourceDir, string targetDir)
    {
        foreach (var file in Directory.GetFiles(sourceDir))
        {
            var name = Path.GetFileName(file);
            if (name.EndsWith(".pdb", StringComparison.OrdinalIgnoreCase)) continue;
            File.Copy(file, Path.Combine(targetDir, name), overwrite: true);
        }

        var wwwSrc = Path.Combine(sourceDir, "www");
        if (Directory.Exists(wwwSrc))
        {
            CopyDirectoryRecursive(wwwSrc, Path.Combine(targetDir, "www"));
        }

        var runtimesSrc = Path.Combine(sourceDir, "runtimes");
        if (Directory.Exists(runtimesSrc))
        {
            CopyDirectoryRecursive(runtimesSrc, Path.Combine(targetDir, "runtimes"));
        }
    }

    private static void CopyDirectoryRecursive(string src, string dst)
    {
        Directory.CreateDirectory(dst);
        foreach (var file in Directory.GetFiles(src))
        {
            File.Copy(file, Path.Combine(dst, Path.GetFileName(file)), overwrite: true);
        }
        foreach (var dir in Directory.GetDirectories(src))
        {
            CopyDirectoryRecursive(dir, Path.Combine(dst, Path.GetFileName(dir)));
        }
    }

    private static void WriteHelperScripts(string targetDir)
    {
        var setupCmd = "@echo off\r\nstart \"\" \"%~dp0Moriyumi.exe\" --install\r\n";
        var uninstallCmd = "@echo off\r\nstart \"\" \"%~dp0Moriyumi.exe\" --uninstall-integration\r\n";
        File.WriteAllText(Path.Combine(targetDir, "Install-Portable.cmd"), setupCmd, new UTF8Encoding(false));
        File.WriteAllText(Path.Combine(targetDir, "Uninstall-Integration.cmd"), uninstallCmd, new UTF8Encoding(false));
    }

    private static void CreateShortcut(string shortcutPath, string targetExe, string workingDir, string arguments, string description)
    {
        var dir = Path.GetDirectoryName(shortcutPath);
        if (!string.IsNullOrEmpty(dir))
        {
            Directory.CreateDirectory(dir);
        }

        var shellLink = (IShellLinkW)new ShellLinkCoClass();
        try
        {
            shellLink.SetPath(targetExe);
            shellLink.SetWorkingDirectory(workingDir);
            if (!string.IsNullOrEmpty(arguments))
            {
                shellLink.SetArguments(arguments);
            }
            shellLink.SetIconLocation(targetExe, 0);
            if (!string.IsNullOrEmpty(description))
            {
                shellLink.SetDescription(description);
            }

            var persistFile = (IPersistFile)shellLink;
            persistFile.Save(shortcutPath, true);
        }
        finally
        {
            if (Marshal.IsComObject(shellLink))
            {
                Marshal.ReleaseComObject(shellLink);
            }
        }
    }

    [ComImport]
    [Guid("00021401-0000-0000-C000-000000000046")]
    private class ShellLinkCoClass
    {
    }

    [ComImport]
    [InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    [Guid("000214F9-0000-0000-C000-000000000046")]
    private interface IShellLinkW
    {
        void GetPath([Out, MarshalAs(UnmanagedType.LPWStr)] StringBuilder pszFile, int cchMaxPath, IntPtr pfd, uint fFlags);
        void GetIDList(out IntPtr ppidl);
        void SetIDList(IntPtr pidl);
        void GetDescription([Out, MarshalAs(UnmanagedType.LPWStr)] StringBuilder pszName, int cchMaxName);
        void SetDescription([MarshalAs(UnmanagedType.LPWStr)] string pszName);
        void GetWorkingDirectory([Out, MarshalAs(UnmanagedType.LPWStr)] StringBuilder pszDir, int cchMaxPath);
        void SetWorkingDirectory([MarshalAs(UnmanagedType.LPWStr)] string pszDir);
        void GetArguments([Out, MarshalAs(UnmanagedType.LPWStr)] StringBuilder pszArgs, int cchMaxPath);
        void SetArguments([MarshalAs(UnmanagedType.LPWStr)] string pszArgs);
        void GetHotkey(out ushort pwHotkey);
        void SetHotkey(ushort wHotkey);
        void GetShowCmd(out int piShowCmd);
        void SetShowCmd(int iShowCmd);
        void GetIconLocation([Out, MarshalAs(UnmanagedType.LPWStr)] StringBuilder pszIconPath, int cchIconPath, out int piIcon);
        void SetIconLocation([MarshalAs(UnmanagedType.LPWStr)] string pszIconPath, int iIcon);
        void SetRelativePath([MarshalAs(UnmanagedType.LPWStr)] string pszPathRel, uint dwReserved);
        void Resolve(IntPtr hwnd, uint fFlags);
        void SetPath([MarshalAs(UnmanagedType.LPWStr)] string pszFile);
    }

    [ComImport]
    [InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    [Guid("0000010b-0000-0000-C000-000000000046")]
    private interface IPersistFile
    {
        void GetClassID(out Guid pClassID);
        [PreserveSig]
        int IsDirty();
        void Load([MarshalAs(UnmanagedType.LPWStr)] string pszFileName, uint dwMode);
        void Save([MarshalAs(UnmanagedType.LPWStr)] string pszFileName, [MarshalAs(UnmanagedType.Bool)] bool fRemember);
        void SaveCompleted([MarshalAs(UnmanagedType.LPWStr)] string pszFileName);
        void GetCurFile([MarshalAs(UnmanagedType.LPWStr)] out string ppszFileName);
    }

    private static void RegisterMoriFileAssociation(string targetExe)
    {
        using (var ext = Registry.CurrentUser.CreateSubKey(@"Software\Classes\.mori"))
        {
            ext.SetValue("", ProgId);
            ext.SetValue("Content Type", "application/x-moriyumi-vault");
        }
        using (var prog = Registry.CurrentUser.CreateSubKey($@"Software\Classes\{ProgId}"))
        {
            prog.SetValue("", "Moriyumi Encrypted Vault Backup (.mori)");
        }
        using (var icon = Registry.CurrentUser.CreateSubKey($@"Software\Classes\{ProgId}\DefaultIcon"))
        {
            icon.SetValue("", $"\"{targetExe}\",0");
        }
        using (var cmd = Registry.CurrentUser.CreateSubKey($@"Software\Classes\{ProgId}\shell\open\command"))
        {
            cmd.SetValue("", $"\"{targetExe}\" \"%1\"");
        }
    }

    private static void UnregisterMoriFileAssociation()
    {
        try { Registry.CurrentUser.DeleteSubKeyTree(@"Software\Classes\.mori", throwOnMissingSubKey: false); } catch { }
        try { Registry.CurrentUser.DeleteSubKeyTree($@"Software\Classes\{ProgId}", throwOnMissingSubKey: false); } catch { }
    }
}
