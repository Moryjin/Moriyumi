using System.Diagnostics;
using System.IO;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Animation;
using Microsoft.Win32;

namespace Moriyumi.Desktop;

public partial class SetupWizardWindow : Window
{
    private readonly bool _isUninstallMode;
    private bool _isBusy;
    private SetupInstallResult? _installResult;
    private string _uninstallTargetDir;

    public SetupWizardWindow(bool isUninstallMode = false)
    {
        _isUninstallMode = isUninstallMode;
        _uninstallTargetDir = WindowsPortableIntegrator.GetRegisteredInstallLocation()
            ?? AppContext.BaseDirectory.TrimEnd(Path.DirectorySeparatorChar);

        InitializeComponent();

        PathTextBox.Text = WindowsPortableIntegrator.DefaultInstallDir;
        UpdateDiskSpaceIndicator();

        if (_isUninstallMode)
        {
            EnterUninstallMode();
        }
        else
        {
            SetActiveStep(1);
        }
    }

    private void EnterUninstallMode()
    {
        TitleBarCaption.Text = "إلغاء تثبيت Moriyumi";
        StepperPanel.Visibility = Visibility.Collapsed;
        PageWelcome.Visibility = Visibility.Collapsed;
        PageOptions.Visibility = Visibility.Collapsed;
        PageProgress.Visibility = Visibility.Collapsed;
        PageDone.Visibility = Visibility.Collapsed;
        PageUninstall.Visibility = Visibility.Visible;
        UninstallLocationText.Text = $"سيتم إزالة البرنامج والاختصارات وربط ملفات (.mori) من:\n{_uninstallTargetDir}";
        AnimatePageIn(PageUninstall);
    }

    private void TitleBar_MouseLeftButtonDown(object sender, MouseButtonEventArgs e)
    {
        if (e.ChangedButton == MouseButton.Left)
        {
            DragMove();
        }
    }

    private void MinimizeButton_Click(object sender, RoutedEventArgs e) => WindowState = WindowState.Minimized;

    private void CloseButton_Click(object sender, RoutedEventArgs e)
    {
        if (_isBusy) return;
        Close();
    }

    private void InstallMode_Changed(object sender, RoutedEventArgs e)
    {
        if (PathTextBox == null) return;
        var isPortable = RadioPortableMode.IsChecked == true;
        if (isPortable && PathTextBox.Text == WindowsPortableIntegrator.DefaultInstallDir)
        {
            var desktopPortable = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory),
                "Moriyumi-Portable");
            PathTextBox.Text = desktopPortable;
        }
        else if (!isPortable && PathTextBox.Text.EndsWith("Moriyumi-Portable", StringComparison.OrdinalIgnoreCase))
        {
            PathTextBox.Text = WindowsPortableIntegrator.DefaultInstallDir;
        }
        UpdateDiskSpaceIndicator();
    }

    private void NextToOptions_Click(object sender, RoutedEventArgs e)
    {
        var isPortable = RadioPortableMode.IsChecked == true;
        OptionsSubtitle.Text = isPortable
            ? "اختر مجلد النسخة المحمولة (أو الفلاشة) — سيتم إنشاء portable.flag ومجلد MoriyumiData تلقائياً:"
            : "حدد مجلد التثبيت القياسي واختر الاختصارات والربط الذي تريده مع نظام ويندوز:";
        SetActiveStep(2);
    }

    private void BackToWelcome_Click(object sender, RoutedEventArgs e) => SetActiveStep(1);

    private void BrowseFolder_Click(object sender, RoutedEventArgs e)
    {
        var dialog = new OpenFolderDialog
        {
            Title = "اختر مجلد تثبيت Moriyumi v6.0.0 «ريماي»",
            InitialDirectory = Directory.Exists(PathTextBox.Text)
                ? PathTextBox.Text
                : Environment.GetFolderPath(Environment.SpecialFolder.UserProfile),
        };
        if (dialog.ShowDialog(this) == true && !string.IsNullOrWhiteSpace(dialog.FolderName))
        {
            var chosen = dialog.FolderName.TrimEnd(Path.DirectorySeparatorChar);
            if (!chosen.EndsWith("Moriyumi", StringComparison.OrdinalIgnoreCase) &&
                !chosen.EndsWith("Moriyumi-Portable", StringComparison.OrdinalIgnoreCase))
            {
                chosen = Path.Combine(chosen, RadioPortableMode.IsChecked == true ? "Moriyumi-Portable" : "Moriyumi");
            }
            PathTextBox.Text = chosen;
            UpdateDiskSpaceIndicator();
        }
    }

    private void PathTextBox_TextChanged(object sender, TextChangedEventArgs e) => UpdateDiskSpaceIndicator();

    private void UpdateDiskSpaceIndicator()
    {
        if (DiskSpaceInfo == null) return;
        try
        {
            var root = Path.GetPathRoot(Path.GetFullPath(PathTextBox.Text));
            if (!string.IsNullOrEmpty(root))
            {
                var drive = new DriveInfo(root);
                if (drive.IsReady)
                {
                    var freeGb = drive.AvailableFreeSpace / (1024.0 * 1024.0 * 1024.0);
                    DiskSpaceInfo.Text = $"المساحة المتاحة على {drive.Name.TrimEnd('\\')}: {freeGb:F1} GB · المطلوب: ~75 MB · بلا صلاحيات مسؤول";
                    return;
                }
            }
        }
        catch { }
        DiskSpaceInfo.Text = "الحجم المطلوب: ~75 MB · تثبيت نظيف بلا صلاحيات مسؤول";
    }

    private async void StartInstall_Click(object sender, RoutedEventArgs e)
    {
        if (_isBusy) return;
        var targetDir = PathTextBox.Text?.Trim();
        if (string.IsNullOrWhiteSpace(targetDir))
        {
            MessageBox.Show("يرجى اختيار مجلد تثبيت صالح أولاً.", "مثبّت Moriyumi", MessageBoxButton.OK, MessageBoxImage.Warning);
            return;
        }

        _isBusy = true;
        CloseBtn.IsEnabled = false;
        InstallLogPanel.Children.Clear();
        ProgressFill.Width = 0;
        ProgressPercentText.Text = "0%";
        SetActiveStep(3);

        var request = new SetupInstallRequest(
            TargetDirectory: targetDir,
            IsPortableMode: RadioPortableMode.IsChecked == true,
            CreateDesktopShortcut: ChkDesktopShortcut.IsChecked == true,
            CreateStartMenuShortcut: ChkStartMenuShortcut.IsChecked == true,
            RegisterMoriExtension: ChkMoriAssoc.IsChecked == true);

        var progress = new Progress<(int Percent, string Message)>(report =>
        {
            ProgressStepCaption.Text = report.Message;
            ProgressPercentText.Text = $"{report.Percent}%";
            AnimateProgressBar(report.Percent);
            AppendLogLine(report.Message, isSuccess: report.Percent == 100);
        });

        try
        {
            _installResult = await Task.Run(() =>
            {
                var result = WindowsPortableIntegrator.InstallSetup(request, progress);
                Thread.Sleep(280);
                return result;
            });

            SummaryModeText.Text = _installResult.IsPortableMode
                ? "• الوضع: نسخة محمولة مستقلة (Portable + portable.flag)"
                : "• الوضع: تثبيت قياسي مسجّل في «التطبيقات المثبّتة» على ويندوز";
            SummaryInstallDirText.Text = $"• مجلد البرنامج: {_installResult.TargetDirectory}";
            SummaryVaultDirText.Text = $"• موقع الخزنة: {_installResult.VaultDirectory}";

            _isBusy = false;
            CloseBtn.IsEnabled = true;
            SetActiveStep(4);

            if (ChkLaunchAfter.IsChecked == true)
            {
                await Task.Delay(550);
                LaunchInstalledAndClose();
            }
        }
        catch (Exception ex)
        {
            _isBusy = false;
            CloseBtn.IsEnabled = true;
            AppendLogLine($"تعذر إكمال التثبيت: {ex.Message}", isError: true);
            MessageBox.Show(
                $"حدث خطأ أثناء التثبيت:\n{ex.Message}\n\nتأكد من إغلاق أي نسخة مفتوحة من Moriyumi والمحاولة مجدداً.",
                "مثبّت Moriyumi v6.0.0 «ريماي»",
                MessageBoxButton.OK,
                MessageBoxImage.Error);
            SetActiveStep(2);
        }
    }

    private void LaunchInstalledApp_Click(object sender, RoutedEventArgs e) => LaunchInstalledAndClose();

    private void LaunchInstalledAndClose()
    {
        if (_installResult != null && File.Exists(_installResult.InstalledExePath))
        {
            try
            {
                Process.Start(new ProcessStartInfo
                {
                    FileName = _installResult.InstalledExePath,
                    WorkingDirectory = _installResult.TargetDirectory,
                    UseShellExecute = true,
                });
            }
            catch { }
        }
        Close();
    }

    private async void ConfirmUninstall_Click(object sender, RoutedEventArgs e)
    {
        if (_isBusy) return;
        _isBusy = true;
        ConfirmUninstallBtn.IsEnabled = false;
        CloseBtn.IsEnabled = false;

        var deleteVault = ChkDeleteVaultOnUninstall.IsChecked == true;
        try
        {
            await Task.Run(() => WindowsPortableIntegrator.UninstallSetup(_uninstallTargetDir, deleteVault));
            MessageBox.Show(
                deleteVault
                    ? "تم إلغاء تثبيت Moriyumi وحذف مجلد البيانات بنجاح."
                    : "تم إلغاء تثبيت Moriyumi وإزالة الاختصارات بنجاح.\nملاحظاتك وخزنتك بقيت محفوظة بأمان في مجلد AppData.",
                "Moriyumi v6.0.0 «ريماي»",
                MessageBoxButton.OK,
                MessageBoxImage.Information);
            Close();
        }
        catch (Exception ex)
        {
            _isBusy = false;
            ConfirmUninstallBtn.IsEnabled = true;
            CloseBtn.IsEnabled = true;
            MessageBox.Show($"تعذر إكمال الإزالة: {ex.Message}", "Moriyumi", MessageBoxButton.OK, MessageBoxImage.Error);
        }
    }

    private void SetActiveStep(int step)
    {
        PageWelcome.Visibility = step == 1 ? Visibility.Visible : Visibility.Collapsed;
        PageOptions.Visibility = step == 2 ? Visibility.Visible : Visibility.Collapsed;
        PageProgress.Visibility = step == 3 ? Visibility.Visible : Visibility.Collapsed;
        PageDone.Visibility = step == 4 ? Visibility.Visible : Visibility.Collapsed;

        var targetPage = step switch
        {
            1 => PageWelcome,
            2 => PageOptions,
            3 => PageProgress,
            _ => PageDone,
        };
        AnimatePageIn(targetPage);

        UpdateStepBadge(StepBadge1, StepBadgeText1, StepLabel1, 1, step);
        UpdateStepBadge(StepBadge2, StepBadgeText2, StepLabel2, 2, step);
        UpdateStepBadge(StepBadge3, StepBadgeText3, StepLabel3, 3, step);
        UpdateStepBadge(StepBadge4, StepBadgeText4, StepLabel4, 4, step);
    }

    private static void UpdateStepBadge(Border badge, TextBlock num, TextBlock label, int index, int activeStep)
    {
        if (index < activeStep)
        {
            badge.Background = new SolidColorBrush(Color.FromArgb(0x30, 0x66, 0xE6, 0xB0));
            badge.BorderBrush = new SolidColorBrush(Color.FromArgb(0xCC, 0x66, 0xE6, 0xB0));
            num.Text = "✓";
            num.Foreground = new SolidColorBrush(Color.FromRgb(0x9C, 0xF7, 0xD0));
            label.Foreground = new SolidColorBrush(Color.FromRgb(0xB7, 0xF0, 0xD8));
            label.FontWeight = FontWeights.Normal;
        }
        else if (index == activeStep)
        {
            badge.Background = new SolidColorBrush(Color.FromArgb(0x36, 0x7B, 0xE3, 0xFF));
            badge.BorderBrush = new SolidColorBrush(Color.FromArgb(0xDD, 0x7B, 0xE3, 0xFF));
            num.Text = index.ToString();
            num.Foreground = Brushes.White;
            label.Foreground = new SolidColorBrush(Color.FromRgb(0xF4, 0xF8, 0xFF));
            label.FontWeight = FontWeights.SemiBold;
        }
        else
        {
            badge.Background = new SolidColorBrush(Color.FromArgb(0x12, 0xFF, 0xFF, 0xFF));
            badge.BorderBrush = new SolidColorBrush(Color.FromArgb(0x2C, 0xFF, 0xFF, 0xFF));
            num.Text = index.ToString();
            num.Foreground = new SolidColorBrush(Color.FromRgb(0x8E, 0xA6, 0xC4));
            label.Foreground = new SolidColorBrush(Color.FromRgb(0x8E, 0xA6, 0xC4));
            label.FontWeight = FontWeights.Normal;
        }
    }

    private void AnimateProgressBar(int percent)
    {
        var trackWidth = ProgressTrack.ActualWidth > 0 ? ProgressTrack.ActualWidth - 2 : 480;
        var targetWidth = Math.Max(0, Math.Min(trackWidth, trackWidth * (percent / 100.0)));
        var anim = new DoubleAnimation
        {
            To = targetWidth,
            Duration = TimeSpan.FromMilliseconds(260),
            EasingFunction = new CubicEase { EasingMode = EasingMode.EaseOut },
        };
        ProgressFill.BeginAnimation(WidthProperty, anim);
    }

    private void AppendLogLine(string text, bool isSuccess = false, bool isError = false)
    {
        var prefix = isError ? "✕ " : "✓ ";
        var color = isError
            ? Color.FromRgb(0xFD, 0xA4, 0xAF)
            : isSuccess
                ? Color.FromRgb(0x88, 0xF3, 0xC8)
                : Color.FromRgb(0xC9, 0xDF, 0xF5);

        var row = new TextBlock
        {
            Text = prefix + text,
            Foreground = new SolidColorBrush(color),
            FontSize = 12.2,
            Margin = new Thickness(0, 0, 0, 7),
            TextWrapping = TextWrapping.Wrap,
        };
        InstallLogPanel.Children.Add(row);
        LogScrollViewer.ScrollToEnd();
    }

    private static void AnimatePageIn(UIElement page)
    {
        page.Opacity = 0;
        var anim = new DoubleAnimation(0, 1, TimeSpan.FromMilliseconds(200))
        {
            EasingFunction = new CubicEase { EasingMode = EasingMode.EaseOut },
        };
        page.BeginAnimation(OpacityProperty, anim);
    }
}
