using System.Windows;
using System.Windows.Threading;

namespace Holzwerk.App;

public partial class App : Application
{
    protected override void OnStartup(StartupEventArgs e)
    {
        // Deutsche Zahlenformate (Komma) in der ganzen Oberfläche
        var de = System.Globalization.CultureInfo.GetCultureInfo("de-DE");
        Thread.CurrentThread.CurrentCulture = de;
        Thread.CurrentThread.CurrentUICulture = de;
        FrameworkElement.LanguageProperty.OverrideMetadata(typeof(FrameworkElement),
            new FrameworkPropertyMetadata(System.Windows.Markup.XmlLanguage.GetLanguage("de-DE")));
        DispatcherUnhandledException += Fehler;
        base.OnStartup(e);
    }

    private static void Fehler(object sender, DispatcherUnhandledExceptionEventArgs e)
    {
        MessageBox.Show(e.Exception.Message, "Holzwerk – Fehler", MessageBoxButton.OK, MessageBoxImage.Warning);
        e.Handled = true;
    }
}
