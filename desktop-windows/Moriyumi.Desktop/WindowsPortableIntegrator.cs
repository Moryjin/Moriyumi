using System.IO;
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

/// <summary>
/// Zero-Admin (HKCU-only) Portable Installer &amp; Windows Shell Integrator for Moriyumi v6.0.0 «ريماي».
/// Supports copying to any folder or USB drive, portable.flag data isolation, Desktop &amp; Start Menu
/// shortcuts, and .mori encrypted backup file association without requiring UAC elevation.
/// </summary>
public static class WindowsPortableIntegrator
{
    private const string ProgId = "Moriyumi.EncryptedVault";
    private const string ShortcutFileName = "Moriyumi.lnk";

    public static string DefaultInstallDir =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Programs", "Moriyumi");

    private static string DesktopShortcutPath =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory), ShortcutFileName);

    private static string StartMenuFolderPath =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), "Moriyumi");

    private static string StartMenuShortcutPath =>
        Path.Combine(StartMenuFolderPath, ShortcutFileName);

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
            CreateShortcut(DesktopShortcutPath, targetExe, targetDir, "Moriyumi v6.0.0 «ريماي» — خزنة العقل الثاني");
        }
        else if (File.Exists(DesktopShortcutPath))
        {
            File.Delete(DesktopShortcutPath);
        }

        if (req.CreateStartMenuShortcut)
        {
            Directory.CreateDirectory(StartMenuFolderPath);
            CreateShortcut(StartMenuShortcutPath, targetExe, targetDir, "Moriyumi v6.0.0 «ريماي» — خزنة العقل الثاني");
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

    private static void CreateShortcut(string shortcutPath, string targetExe, string workingDir, string description)
    {
        var shellType = Type.GetTypeFromProgID("WScript.Shell");
        if (shellType == null) return;
        dynamic? shell = Activator.CreateInstance(shellType);
        if (shell == null) return;
        try
        {
            dynamic shortcut = shell.CreateShortcut(shortcutPath);
            shortcut.TargetPath = targetExe;
            shortcut.WorkingDirectory = workingDir;
            shortcut.IconLocation = $"{targetExe},0";
            shortcut.Description = description;
            shortcut.Save();
        }
        finally
        {
            if (Marshal.IsComObject(shell)) Marshal.ReleaseComObject(shell);
        }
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
