package farmacia;

import farmacia.repositorio.RepositorioArquivo;
import farmacia.servico.DadosIniciais;
import farmacia.servico.FarmaciaService;
import farmacia.ui.JanelaPrincipal;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Locale;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        SwingUtilities.invokeLater(Main::iniciar);
    }

    private static void iniciar() {
        Thread.currentThread().setUncaughtExceptionHandler((thread, erro) -> {
            erro.printStackTrace();
            mostrarErro("Ocorreu um erro inesperado:\n" + erro);
        });
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            // Sem o visual do sistema, o Java usa o visual padrão.
        }
        try {
            RepositorioArquivo repositorio = new RepositorioArquivo(arquivoDeDados());
            boolean primeiroUso = !repositorio.existe();
            FarmaciaService servico = new FarmaciaService(repositorio, Clock.systemDefaultZone());
            if (primeiroUso) {
                DadosIniciais.popular(servico);
            }
            new JanelaPrincipal(servico).setVisible(true);
        } catch (RuntimeException e) {
            e.printStackTrace();
            mostrarErro("O sistema não pôde ser iniciado.\n" + e.getMessage());
            System.exit(1);
        }
    }

    /** Pode ser trocado com {@code -Dfarmacia.dados=caminho}. */
    private static Path arquivoDeDados() {
        String informado = System.getProperty("farmacia.dados");
        if (informado != null && !informado.isBlank()) {
            return Path.of(informado);
        }
        return Path.of(System.getProperty("user.home"), ".farmacia-sistema", "farmacia.dat");
    }

    private static void mostrarErro(String mensagem) {
        JOptionPane.showMessageDialog(null, mensagem, "Erro", JOptionPane.ERROR_MESSAGE);
    }
}
