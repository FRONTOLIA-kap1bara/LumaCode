using System;
using System.Diagnostics;
using System.IO;
using System.Text;
using System.Windows.Forms;

internal static class LumaCodeLauncher
{
    [STAThread]
    private static int Main(string[] args)
    {
        string launcherDirectory = AppDomain.CurrentDomain.BaseDirectory;
        string targetDirectory = Path.Combine(launcherDirectory, "dist", "LumaCode");
        string targetPath = Path.Combine(targetDirectory, "LumaCode.exe");

        if (!File.Exists(targetPath))
        {
            MessageBox.Show(
                "dist\\LumaCode\\LumaCode.exe が見つかりません。\nLumaCode.exe と dist フォルダーを同じ場所に置いてください。",
                "LumaCode",
                MessageBoxButtons.OK,
                MessageBoxIcon.Error);
            return 1;
        }

        try
        {
            ProcessStartInfo startInfo = new ProcessStartInfo(targetPath)
            {
                Arguments = BuildArguments(args),
                WorkingDirectory = targetDirectory,
                UseShellExecute = false
            };
            Process.Start(startInfo);
            return 0;
        }
        catch (Exception exception)
        {
            MessageBox.Show(
                "LumaCodeを起動できませんでした。\n" + exception.Message,
                "LumaCode",
                MessageBoxButtons.OK,
                MessageBoxIcon.Error);
            return 1;
        }
    }

    private static string BuildArguments(string[] args)
    {
        string[] quotedArgs = Array.ConvertAll(args, QuoteArgument);
        return string.Join(" ", quotedArgs);
    }

    private static string QuoteArgument(string argument)
    {
        if (argument.Length > 0 && argument.IndexOfAny(new[] { ' ', '\t', '\n', '\v', '"' }) < 0)
        {
            return argument;
        }

        StringBuilder result = new StringBuilder();
        result.Append('"');
        int backslashCount = 0;

        foreach (char character in argument)
        {
            if (character == '\\')
            {
                backslashCount++;
                continue;
            }

            if (character == '"')
            {
                result.Append('\\', backslashCount * 2 + 1);
                result.Append('"');
                backslashCount = 0;
                continue;
            }

            result.Append('\\', backslashCount);
            result.Append(character);
            backslashCount = 0;
        }

        result.Append('\\', backslashCount * 2);
        result.Append('"');
        return result.ToString();
    }
}
