// Inicializador para Windows: abre o Farmacia.jar que está na mesma pasta.
using System;
using System.ComponentModel;
using System.Diagnostics;
using System.IO;
using System.Windows.Forms;

internal static class Inicializador
{
    [STAThread]
    private static int Main()
    {
        string pasta = AppDomain.CurrentDomain.BaseDirectory;
        string jar = Path.Combine(pasta, "Farmacia.jar");
        if (!File.Exists(jar))
        {
            return Erro("Arquivo Farmacia.jar não encontrado.\n"
                + "Extraia o ZIP inteiro antes de abrir o programa.");
        }

        // Prefere o Java que acompanha o programa; sem ele, usa o instalado no computador.
        string java = Path.Combine(pasta, "runtime", "bin", "javaw.exe");
        if (!File.Exists(java))
        {
            java = "javaw.exe";
        }

        try
        {
            ProcessStartInfo inicio = new ProcessStartInfo(java, "-jar \"" + jar + "\"");
            inicio.UseShellExecute = false;
            inicio.WorkingDirectory = pasta;
            Process.Start(inicio);
            return 0;
        }
        catch (Win32Exception)
        {
            return Erro("Java não encontrado. Instale o Java 17 ou superior.");
        }
    }

    private static int Erro(string mensagem)
    {
        MessageBox.Show(mensagem, "Sistema de Farmácia", MessageBoxButtons.OK, MessageBoxIcon.Error);
        return 1;
    }
}
