package farmacia.ui;

import farmacia.modelo.Cliente;
import farmacia.modelo.Produto;
import farmacia.modelo.Venda;
import farmacia.servico.FarmaciaService;
import farmacia.servico.ItemCarrinho;
import farmacia.servico.Orcamento;
import farmacia.servico.RegraNegocioException;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

class PainelVendas extends JPanel implements Atualizavel {

    private static final long serialVersionUID = 1L;

    private final transient FarmaciaService servico;
    /** Id do produto e quantidade, na ordem em que foram adicionados. */
    private final Map<Integer, Integer> carrinho = new LinkedHashMap<>();
    private final List<Integer> linhas = new ArrayList<>();

    private final JComboBox<Produto> produtos = new JComboBox<>();
    private final JSpinner quantidade = new JSpinner(new SpinnerNumberModel(1, 1, 9999, 1));
    private final JComboBox<Cliente> clientes = new JComboBox<>();
    private final JTextField receita = new JTextField(18);
    private final ModeloTabela modelo = new ModeloTabela(
            new String[]{"Produto", "Quantidade", "Preço unitário", "Subtotal", "Exigência"},
            String.class, Integer.class, BigDecimal.class, BigDecimal.class, String.class);
    private final JTable tabela = new JTable(modelo);
    private final JLabel totais = new JLabel();
    private final JLabel aviso = new JLabel(" ");

    PainelVendas(FarmaciaService servico) {
        super(new BorderLayout(8, 8));
        this.servico = servico;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        Ui.configurar(tabela);

        produtos.setRenderer(PainelVendas.<Produto>renderizador(p -> p == null ? "Nenhum produto cadastrado"
                : p.getNome() + "  |  " + Formato.dinheiro(p.getPreco()) + "  |  estoque: " + p.getEstoque()));
        clientes.setRenderer(PainelVendas.<Cliente>renderizador(
                c -> c == null ? "Consumidor não identificado" : c.toString()));
        clientes.addActionListener(evento -> atualizarTotais());

        add(Ui.linha(new JLabel("Produto:"), produtos, new JLabel("Quantidade:"), quantidade,
                Ui.botao("Adicionar", this::adicionar)), BorderLayout.NORTH);
        add(Ui.rolagem(tabela), BorderLayout.CENTER);

        totais.setFont(totais.getFont().deriveFont(Font.BOLD, 16f));
        JPanel rodape = new JPanel();
        rodape.setLayout(new BoxLayout(rodape, BoxLayout.Y_AXIS));
        rodape.add(Ui.linha(new JLabel("Cliente:"), clientes, new JLabel("Nº da receita:"), receita));
        rodape.add(Ui.linha(totais));
        rodape.add(Ui.linha(aviso));
        rodape.add(Ui.linha(Ui.botao("Remover item", this::remover),
                Ui.botao("Limpar carrinho", this::limpar),
                Ui.botao("Finalizar venda", this::finalizar)));
        add(rodape, BorderLayout.SOUTH);
        atualizar();
    }

    @Override
    public void atualizar() {
        Produto produtoAtual = (Produto) produtos.getSelectedItem();
        Cliente clienteAtual = (Cliente) clientes.getSelectedItem();

        List<Produto> lista = servico.produtos();
        DefaultComboBoxModel<Produto> opcoes = new DefaultComboBoxModel<>();
        lista.forEach(opcoes::addElement);
        if (produtoAtual != null) {
            lista.stream().filter(p -> p.getId() == produtoAtual.getId())
                    .findFirst().ifPresent(opcoes::setSelectedItem);
        }
        produtos.setModel(opcoes);

        DefaultComboBoxModel<Cliente> pessoas = new DefaultComboBoxModel<>();
        pessoas.addElement(null);
        for (Cliente cliente : servico.clientes()) {
            pessoas.addElement(cliente);
            if (clienteAtual != null && cliente.getId() == clienteAtual.getId()) {
                pessoas.setSelectedItem(cliente);
            }
        }
        clientes.setModel(pessoas);

        carrinho.keySet().removeIf(id -> lista.stream().noneMatch(p -> p.getId() == id));
        atualizarCarrinho();
    }

    private void adicionar() {
        Ui.executar(this, () -> {
            Produto produto = (Produto) produtos.getSelectedItem();
            if (produto == null) {
                throw new RegraNegocioException("Cadastre um produto antes de vender.");
            }
            Map<Integer, Integer> novo = new LinkedHashMap<>(carrinho);
            novo.merge(produto.getId(), (Integer) quantidade.getValue(), Integer::sum);
            servico.orcar(itens(novo), null);
            carrinho.clear();
            carrinho.putAll(novo);
            quantidade.setValue(1);
            atualizarCarrinho();
        });
    }

    private void remover() {
        Ui.executar(this, () -> {
            carrinho.remove(linhas.get(Ui.selecionada(tabela)));
            atualizarCarrinho();
        });
    }

    private void limpar() {
        carrinho.clear();
        receita.setText("");
        clientes.setSelectedItem(null);
        atualizarCarrinho();
    }

    private void finalizar() {
        Ui.executar(this, () -> {
            Venda venda = servico.registrarVenda(itens(carrinho), idDoCliente(), receita.getText());
            limpar();
            atualizar();
            Comprovante.mostrar(this, venda);
        });
    }

    private void atualizarCarrinho() {
        modelo.setRowCount(0);
        linhas.clear();
        carrinho.forEach((id, qtd) -> {
            Produto produto = servico.produto(id);
            String exigencia = produto.exigeCliente() ? "Receita e cliente"
                    : produto.exigeReceita() ? "Receita" : "-";
            linhas.add(id);
            modelo.addRow(new Object[]{produto.getNome(), qtd, produto.getPreco(),
                    produto.getPreco().multiply(BigDecimal.valueOf(qtd)), exigencia});
        });
        atualizarTotais();
    }

    private void atualizarTotais() {
        BigDecimal zero = BigDecimal.ZERO;
        Orcamento orcamento = new Orcamento(List.of(), zero, zero);
        aviso.setText(" ");
        if (!carrinho.isEmpty()) {
            try {
                orcamento = servico.orcar(itens(carrinho), idDoCliente());
            } catch (RegraNegocioException e) {
                aviso.setText("Atenção: " + e.getMessage());
            }
        }
        totais.setText("Subtotal: " + Formato.dinheiro(orcamento.subtotal())
                + "     Desconto: " + Formato.dinheiro(orcamento.desconto())
                + "     Total: " + Formato.dinheiro(orcamento.total()));
    }

    private Integer idDoCliente() {
        Cliente cliente = (Cliente) clientes.getSelectedItem();
        return cliente == null ? null : cliente.getId();
    }

    private static List<ItemCarrinho> itens(Map<Integer, Integer> mapa) {
        return mapa.entrySet().stream()
                .map(e -> new ItemCarrinho(e.getKey(), e.getValue()))
                .toList();
    }

    private static <T> DefaultListCellRenderer renderizador(Function<T, String> texto) {
        return new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            @SuppressWarnings("unchecked")
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean selecionado, boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                setText(texto.apply((T) valor));
                return this;
            }
        };
    }
}
