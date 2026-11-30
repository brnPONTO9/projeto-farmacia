package farmacia.ui;

import farmacia.modelo.Produto;
import farmacia.servico.FarmaciaService;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

class PainelProdutos extends JPanel implements Atualizavel {

    private static final long serialVersionUID = 1L;
    private static final Color VENCIDO = new Color(255, 205, 205);
    private static final Color ESTOQUE_BAIXO = new Color(255, 240, 180);

    private final transient FarmaciaService servico;
    private transient List<Produto> lista = List.of();

    private final JTextField busca = new JTextField(30);
    private final ModeloTabela modelo = new ModeloTabela(
            new String[]{"Código", "Nome", "Tipo", "Detalhes", "Fabricante", "Preço", "Estoque", "Mínimo", "Validade"},
            Integer.class, String.class, String.class, String.class, String.class,
            BigDecimal.class, Integer.class, Integer.class, LocalDate.class);

    private final JTable tabela = new JTable(modelo) {
        private static final long serialVersionUID = 1L;

        @Override
        public Component prepareRenderer(TableCellRenderer renderizador, int linha, int coluna) {
            Component celula = super.prepareRenderer(renderizador, linha, coluna);
            if (!isRowSelected(linha)) {
                Produto produto = lista.get(convertRowIndexToModel(linha));
                celula.setBackground(produto.estaVencido(servico.hoje()) ? VENCIDO
                        : produto.estaComEstoqueBaixo() ? ESTOQUE_BAIXO : getBackground());
                celula.setForeground(getForeground());
            }
            return celula;
        }
    };

    PainelProdutos(FarmaciaService servico) {
        super(new BorderLayout(8, 8));
        this.servico = servico;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        Ui.configurar(tabela);
        int[] larguras = {55, 170, 100, 220, 130, 80, 60, 55, 80};
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                atualizar();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                atualizar();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                atualizar();
            }
        });

        add(Ui.linha(new JLabel("Buscar:"), busca), BorderLayout.NORTH);
        add(Ui.rolagem(tabela), BorderLayout.CENTER);
        add(Ui.linha(Ui.botao("Novo", this::novo),
                Ui.botao("Editar", this::editar),
                Ui.botao("Entrada de estoque", this::entrada),
                Ui.botao("Excluir", this::excluir),
                new JLabel("   Vermelho: vencido   |   Amarelo: estoque baixo")), BorderLayout.SOUTH);
        atualizar();
    }

    @Override
    public void atualizar() {
        lista = servico.buscarProdutos(busca.getText());
        modelo.setRowCount(0);
        for (Produto p : lista) {
            modelo.addRow(new Object[]{p.getId(), p.getNome(), p.getTipo(), p.getDetalhes(),
                    p.getFabricante(), p.getPreco(), p.getEstoque(), p.getEstoqueMinimo(), p.getValidade()});
        }
    }

    private void novo() {
        DialogoProduto.abrir(this, servico, null);
        atualizar();
    }

    private void editar() {
        Ui.executar(this, () -> DialogoProduto.abrir(this, servico, selecionado()));
        atualizar();
    }

    private void entrada() {
        Ui.executar(this, () -> {
            Produto produto = selecionado();
            String texto = JOptionPane.showInputDialog(this,
                    "Quantidade recebida de \"" + produto.getNome() + "\":",
                    "Entrada de estoque", JOptionPane.QUESTION_MESSAGE);
            if (texto != null) {
                servico.registrarEntrada(produto.getId(), Formato.lerInteiro(texto, "Quantidade"));
            }
        });
        atualizar();
    }

    private void excluir() {
        Ui.executar(this, () -> {
            Produto produto = selecionado();
            if (Ui.confirmar(this, "Excluir o produto \"" + produto.getNome() + "\"?")) {
                servico.removerProduto(produto.getId());
            }
        });
        atualizar();
    }

    private Produto selecionado() {
        return lista.get(Ui.selecionada(tabela));
    }
}
