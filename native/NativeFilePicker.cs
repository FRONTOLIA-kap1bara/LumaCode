using System;
using System.IO;
using System.Text;
using System.Windows.Forms;
using System.Runtime.InteropServices;
using Microsoft.Win32;

// Tiny Windows-only bridge to the modern Explorer common-item dialogs.
internal static class NativeFilePicker
{
    [STAThread]
    private static int Main(string[] args)
    {
        if (args.Length >= 2 && args[0] == "register")
        {
            int pid;
            if (args.Length == 3 && int.TryParse(args[2], out pid)) StyleCaption(pid, args[1]);
            return RegisterApplication(args[1]);
        }
        if (args.Length < 3) return 2;
        string mode = args[0];
        string output = args[1];
        string initial = Directory.Exists(args[2]) ? args[2] : Environment.GetFolderPath(Environment.SpecialFolder.MyDocuments);
        string suggested = args.Length > 3 ? args[3] : "";
        string[] selected = new string[0];

        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);

        if (mode == "open")
        {
            using (OpenFileDialog dialog = new OpenFileDialog())
            {
                dialog.Title = "ファイルを開く";
                dialog.InitialDirectory = initial;
                dialog.Filter = "すべてのファイル (*.*)|*.*";
                dialog.Multiselect = true;
                dialog.AutoUpgradeEnabled = true;
                dialog.RestoreDirectory = true;
                if (dialog.ShowDialog() == DialogResult.OK) selected = dialog.FileNames;
            }
        }
        else if (mode == "save")
        {
            using (SaveFileDialog dialog = new SaveFileDialog())
            {
                dialog.Title = "名前を付けて保存";
                dialog.InitialDirectory = initial;
                dialog.FileName = suggested;
                dialog.Filter = "すべてのファイル (*.*)|*.*";
                dialog.AutoUpgradeEnabled = true;
                dialog.RestoreDirectory = true;
                dialog.OverwritePrompt = true;
                if (dialog.ShowDialog() == DialogResult.OK) selected = new string[] { dialog.FileName };
            }
        }
        else if (mode == "folder")
        {
            string folder = PickFolder(initial);
            if (!String.IsNullOrEmpty(folder)) selected = new string[] { folder };
        }
        else return 3;

        File.WriteAllLines(output, selected, new UTF8Encoding(false));
        return 0;
    }

    [DllImport("dwmapi.dll")]
    private static extern int DwmSetWindowAttribute(IntPtr window, int attribute, ref int value, int size);

    // Keep Windows in charge of hit testing, caption buttons and snap layouts.
    private static void StyleCaption(int pid, string executable)
    {
        try
        {
            if (SystemInformation.HighContrast) return;
            using (var editor = System.Diagnostics.Process.GetProcessById(pid))
            {
                if (!string.Equals(editor.MainModule.FileName, executable, StringComparison.OrdinalIgnoreCase)) return;
                IntPtr window = editor.MainWindowHandle;
                if (window == IntPtr.Zero) return;
                const int DWMWA_CAPTION_COLOR = 35, DWMWA_TEXT_COLOR = 36;
                int background = 0x271D17, foreground = 0xF5ECE6; // COLORREF is BGR.
                if (DwmSetWindowAttribute(window, DWMWA_CAPTION_COLOR, ref background, sizeof(int)) == 0)
                    DwmSetWindowAttribute(window, DWMWA_TEXT_COLOR, ref foreground, sizeof(int));
            }
        }
        catch (Exception) { /* Optional on older Windows or if the editor has already closed. */ }
    }

    private static int RegisterApplication(string executablePath)
    {
        try
        {
            string exe = Path.GetFullPath(executablePath);
            if (!File.Exists(exe)) return 4;
            string icon = "\"" + exe + "\",0";
            string command = "\"" + exe + "\" \"%1\"";
            string progId = "LumaCode.SourceFile";
            string[] extensions = new string[] {
                ".java", ".kt", ".kts", ".js", ".jsx", ".ts", ".tsx", ".mjs",
                ".vue", ".astro", ".py", ".pyw", ".html", ".htm", ".xml", ".svg",
                ".css", ".scss", ".sass", ".less", ".json", ".jsonc", ".sql", ".md",
                ".markdown", ".yaml", ".yml", ".toml", ".c", ".h", ".cpp", ".hpp",
                ".cc", ".cs", ".rs", ".go", ".sh", ".bash", ".ps1", ".bat", ".cmd",
                ".txt", ".log", ".properties", ".ini", ".env"
            };

            using (RegistryKey app = Registry.CurrentUser.CreateSubKey(@"Software\Classes\Applications\LumaCode.exe"))
            {
                app.SetValue("FriendlyAppName", "LumaCode", RegistryValueKind.String);
                using (RegistryKey iconKey = app.CreateSubKey("DefaultIcon")) iconKey.SetValue("", icon, RegistryValueKind.String);
                using (RegistryKey commandKey = app.CreateSubKey(@"shell\open\command")) commandKey.SetValue("", command, RegistryValueKind.String);
                using (RegistryKey supported = app.CreateSubKey("SupportedTypes"))
                    foreach (string extension in extensions) supported.SetValue(extension, "", RegistryValueKind.String);
            }

            using (RegistryKey type = Registry.CurrentUser.CreateSubKey(@"Software\Classes\" + progId))
            {
                type.SetValue("", "LumaCode コードファイル", RegistryValueKind.String);
                type.SetValue("FriendlyTypeName", "LumaCode コードファイル", RegistryValueKind.String);
                using (RegistryKey iconKey = type.CreateSubKey("DefaultIcon")) iconKey.SetValue("", icon, RegistryValueKind.String);
                using (RegistryKey commandKey = type.CreateSubKey(@"shell\open\command")) commandKey.SetValue("", command, RegistryValueKind.String);
            }

            using (RegistryKey capabilities = Registry.CurrentUser.CreateSubKey(@"Software\LumaCode\Capabilities"))
            {
                capabilities.SetValue("ApplicationName", "LumaCode", RegistryValueKind.String);
                capabilities.SetValue("ApplicationDescription", "超絶軽量・爆速起動のコードエディタ", RegistryValueKind.String);
                using (RegistryKey associations = capabilities.CreateSubKey("FileAssociations"))
                    foreach (string extension in extensions) associations.SetValue(extension, progId, RegistryValueKind.String);
            }

            using (RegistryKey registered = Registry.CurrentUser.CreateSubKey(@"Software\RegisteredApplications"))
                registered.SetValue("LumaCode", @"Software\LumaCode\Capabilities", RegistryValueKind.String);

            using (RegistryKey appPath = Registry.CurrentUser.CreateSubKey(@"Software\Microsoft\Windows\CurrentVersion\App Paths\LumaCode.exe"))
            {
                appPath.SetValue("", exe, RegistryValueKind.String);
                appPath.SetValue("Path", Path.GetDirectoryName(exe), RegistryValueKind.String);
            }

            foreach (string extension in extensions)
            {
                using (RegistryKey openWith = Registry.CurrentUser.CreateSubKey(@"Software\Classes\" + extension + @"\OpenWithProgids"))
                    openWith.SetValue(progId, "", RegistryValueKind.String);
                using (RegistryKey openWithList = Registry.CurrentUser.CreateSubKey(@"Software\Classes\" + extension + @"\OpenWithList\LumaCode.exe")) { }
            }

            SHChangeNotify(0x08000000u, 0u, IntPtr.Zero, IntPtr.Zero); // SHCNE_ASSOCCHANGED
            return 0;
        }
        catch { return 5; }
    }

    [DllImport("shell32.dll")]
    private static extern void SHChangeNotify(uint eventId, uint flags, IntPtr item1, IntPtr item2);

    private static string PickFolder(string initial)
    {
        IFileDialog dialog = (IFileDialog)new FileOpenDialogCom();
        IShellItem initialItem = null;
        IShellItem result = null;
        try
        {
            dialog.SetOptions(0x20u | 0x40u | 0x800u); // PICKFOLDERS | FORCEFILESYSTEM | PATHMUSTEXIST
            dialog.SetTitle("フォルダーを開く");
            dialog.SetOkButtonLabel("フォルダーを選択");
            if (Directory.Exists(initial))
            {
                Guid shellItemId = typeof(IShellItem).GUID;
                SHCreateItemFromParsingName(initial, IntPtr.Zero, ref shellItemId, out initialItem);
                dialog.SetFolder(initialItem);
            }
            int status = dialog.Show(IntPtr.Zero);
            if (status != 0) return null;
            dialog.GetResult(out result);
            IntPtr value;
            result.GetDisplayName(0x80058000u, out value); // SIGDN_FILESYSPATH
            try { return Marshal.PtrToStringUni(value); }
            finally { Marshal.FreeCoTaskMem(value); }
        }
        finally
        {
            if (result != null) Marshal.FinalReleaseComObject(result);
            if (initialItem != null) Marshal.FinalReleaseComObject(initialItem);
            Marshal.FinalReleaseComObject(dialog);
        }
    }

    [DllImport("shell32.dll", CharSet = CharSet.Unicode, PreserveSig = false)]
    private static extern void SHCreateItemFromParsingName(
        string path, IntPtr bindingContext, ref Guid shellItemId, out IShellItem shellItem);

    [ComImport]
    [Guid("DC1C5A9C-E88A-4DDE-A5A1-60F82A20AEF7")]
    [ClassInterface(ClassInterfaceType.None)]
    private class FileOpenDialogCom { }

    [ComImport]
    [Guid("42F85136-DB7E-439C-85F1-E4075D135FC8")]
    [InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    private interface IFileDialog
    {
        [PreserveSig] int Show(IntPtr owner);
        void SetFileTypes(uint count, IntPtr filters);
        void SetFileTypeIndex(uint index);
        void GetFileTypeIndex(out uint index);
        void Advise(IntPtr events, out uint cookie);
        void Unadvise(uint cookie);
        void SetOptions(uint options);
        void GetOptions(out uint options);
        void SetDefaultFolder(IShellItem item);
        void SetFolder(IShellItem item);
        void GetFolder(out IShellItem item);
        void GetCurrentSelection(out IShellItem item);
        void SetFileName([MarshalAs(UnmanagedType.LPWStr)] string name);
        void GetFileName([MarshalAs(UnmanagedType.LPWStr)] out string name);
        void SetTitle([MarshalAs(UnmanagedType.LPWStr)] string title);
        void SetOkButtonLabel([MarshalAs(UnmanagedType.LPWStr)] string text);
        void SetFileNameLabel([MarshalAs(UnmanagedType.LPWStr)] string text);
        void GetResult(out IShellItem item);
    }

    [ComImport]
    [Guid("43826D1E-E718-42EE-BC55-A1E261C37BFE")]
    [InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    private interface IShellItem
    {
        void BindToHandler(IntPtr bindingContext, ref Guid handlerId, ref Guid interfaceId, out IntPtr result);
        void GetParent(out IShellItem parent);
        void GetDisplayName(uint displayName, out IntPtr name);
        void GetAttributes(uint mask, out uint attributes);
        void Compare(IShellItem other, uint hint, out int order);
    }
}
