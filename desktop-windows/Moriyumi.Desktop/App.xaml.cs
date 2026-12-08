using System.IO;
using System.Windows;

namespace Moriyumi.Desktop;

public partial class App : Application
{
    protected override void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);

        var args = e.Args ?? Array.Empty<string>();

        if (args.Any(a => a.Equals("--uninstall-setup", StringComparison.OrdinalIgnoreCase)))
        {
            var uninstallWindow = new SetupWizardWindow(isUninstallMode: true);
            MainWindow = uninstallWindow;
            uninstallWindow.Show();
            return;
        }

        var exeName = Path.GetFileNameWithoutExtension(Environment.ProcessPath ?? "");
        var isSetupLaunch =
            args.Any(a => a.Equals("--setup", StringComparison.OrdinalIgnoreCase)) ||
            exeName.Contains("setup", StringComparison.OrdinalIgnoreCase);

        if (isSetupLaunch)
        {
            var setupWindow = new SetupWizardWindow(isUninstallMode: false);
            MainWindow = setupWindow;
            setupWindow.Show();
            return;
        }

        var mainWindow = new MainWindow();
        MainWindow = mainWindow;
        mainWindow.Show();
    }
}
