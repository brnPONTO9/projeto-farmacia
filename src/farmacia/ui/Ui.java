package farmacia.ui;

import farmacia.repositorio.RepositorioException;
import farmacia.servico.RegraNegocioException;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Function;

/** Componentes e mensagens usados por várias telas. */
final class Ui {

    private Ui() {
    }

    static JButton botao(String texto, Runnable acao) {
        JButton botao = new JButton(texto);
        botao.addActionListener(evento -> acao.run());
        return botao;
    }

    static JPanel linha(Component... componentes) {
        JPanel painel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        for (Component componente : componentes) {
            painel.add(componente);
        }
        return painel;
    }

    static JPanel formulario() {
        return new JPanel(new GridBagLayout());
    }

    static void campo(JPanel formulario, String rotulo, JComponent campo) {
        GridBagConstraints posicao = new GridBagConstraints();
        posicao.gridy = formulario.getComponentCount() / 2;
        posicao.insets = new Insets(3, 4, 3, 4);
        posicao.anchor = GridBagConstraints.WEST;
        JLabel nome = new JLabel(rotulo);
        // Largura fixa para alinhar formulários empilhados no mesmo diálogo.
        nome.setPreferredSize(new Dimension(160, nome.getPreferredSize().height));
        formulario.add(nome, posicao);
        posicao.gridx = 1;
        posicao.weightx = 1;
        posicao.fill = GridBagConstraints.HORIZONTAL;
        formulario.add(campo, posicao);
    }

    static JScrollPane rolagem(JTable tabela) {
        return new JScrollPane(tabela);
    }

    static void configurar(JTable tabela) {
        tabela.setRowHeight(24);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setAutoCreateRowSorter(true);
        tabela.setFillsViewportHeight(true);
        tabela.getTableHeader().setReorderingAllowed(false);
        formatarColunas(tabela, BigDecimal.class, valor -> Formato.dinheiro((BigDecimal) valor));
        formatarColunas(tabela, LocalDate.class, valor -> Formato.data((LocalDate) valor));
        formatarColunas(tabela, LocalDateTime.class, valor -> Formato.dataHora((LocalDateTime) valor));
    }

    /** Posição na lista de origem da linha selecionada, mesmo com a tabela ordenada. */
    static int selecionada(JTable tabela) {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            throw new RegraNegocioException("Selecione uma linha da tabela.");
        }
        return tabela.convertRowIndexToModel(linha);
    }

    /** Executa a ação e mostra o motivo caso ela seja recusada. */
    static boolean executar(Component origem, Runnable acao) {
        try {
            acao.run();
            return true;
        } catch (RegraNegocioException e) {
            JOptionPane.showMessageDialog(origem, e.getMessage(), "Atenção", JOptionPane.WARNING_MESSAGE);
        } catch (RepositorioException e) {
            JOptionPane.showMessageDialog(origem, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }

    /** Reabre o formulário enquanto houver erro, sem perder o que foi digitado. */
    static void dialogo(Component origem, String titulo, JComponent formulario, Runnable salvar) {
        while (JOptionPane.showConfirmDialog(origem, formulario, titulo,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (executar(origem, salvar)) {
                return;
            }
        }
    }

    static boolean confirmar(Component origem, String pergunta) {
        return JOptionPane.showConfirmDialog(origem, pergunta, "Confirmação",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private static void formatarColunas(JTable tabela, Class<?> tipo, Function<Object, String> formato) {
        DefaultTableCellRenderer renderizador = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valor) {
                setText(valor == null ? "" : formato.apply(valor));
            }
        };
        if (tipo == BigDecimal.class) {
            renderizador.setHorizontalAlignment(SwingConstants.RIGHT);
        }
        tabela.setDefaultRenderer(tipo, renderizador);
    }
}
