package farmacia.ui;

import farmacia.modelo.Medicamento;
import farmacia.modelo.Produto;
import farmacia.modelo.ProdutoGeral;
import farmacia.modelo.Tarja;
import farmacia.servico.FarmaciaService;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Formulário de cadastro e edição de produtos. */
final class DialogoProduto {

    private static final String MEDICAMENTO = "Medicamento";
    private static final String GERAL = "Produto geral";

    private DialogoProduto() {
    }

    /** @param atual produto a editar, ou {@code null} para cadastrar um novo */
    static void abrir(Component origem, FarmaciaService servico, Produto atual) {
        JComboBox<String> tipo = new JComboBox<>(new String[]{MEDICAMENTO, GERAL});
        JTextField nome = new JTextField(28);
        JTextField fabricante = new JTextField();
        JTextField preco = new JTextField();
        JTextField estoque = new JTextField("0");
        JTextField minimo = new JTextField("5");
        JTextField validade = new JTextField();
        JTextField principio = new JTextField(28);
        JComboBox<Tarja> tarja = new JComboBox<>(Tarja.values());
        JCheckBox generico = new JCheckBox("Medicamento genérico");
        JTextField categoria = new JTextField(28);

        if (atual != null) {
            nome.setText(atual.getNome());
            fabricante.setText(atual.getFabricante());
            preco.setText(atual.getPreco().toPlainString().replace('.', ','));
            estoque.setText(String.valueOf(atual.getEstoque()));
            minimo.setText(String.valueOf(atual.getEstoqueMinimo()));
            validade.setText(Formato.data(atual.getValidade()));
            tipo.setEnabled(false);
        }
        if (atual instanceof Medicamento m) {
            principio.setText(m.getPrincipioAtivo());
            tarja.setSelectedItem(m.getTarja());
            generico.setSelected(m.isGenerico());
        } else if (atual instanceof ProdutoGeral g) {
            tipo.setSelectedItem(GERAL);
            categoria.setText(g.getCategoria());
        }

        JPanel comuns = Ui.formulario();
        Ui.campo(comuns, "Tipo:", tipo);
        Ui.campo(comuns, "Nome:", nome);
        Ui.campo(comuns, "Fabricante:", fabricante);
        Ui.campo(comuns, "Preço (R$):", preco);
        Ui.campo(comuns, "Estoque:", estoque);
        Ui.campo(comuns, "Estoque mínimo:", minimo);
        Ui.campo(comuns, "Validade (dd/mm/aaaa):", validade);

        JPanel doMedicamento = Ui.formulario();
        Ui.campo(doMedicamento, "Princípio ativo:", principio);
        Ui.campo(doMedicamento, "Tarja:", tarja);
        Ui.campo(doMedicamento, "", generico);

        JPanel doGeral = Ui.formulario();
        Ui.campo(doGeral, "Categoria:", categoria);

        CardLayout cartoes = new CardLayout();
        JPanel especificos = new JPanel(cartoes);
        especificos.add(doMedicamento, MEDICAMENTO);
        especificos.add(doGeral, GERAL);
        cartoes.show(especificos, (String) tipo.getSelectedItem());
        tipo.addActionListener(e -> cartoes.show(especificos, (String) tipo.getSelectedItem()));

        JPanel formulario = new JPanel(new BorderLayout(0, 6));
        formulario.add(comuns, BorderLayout.NORTH);
        formulario.add(especificos, BorderLayout.CENTER);

        Ui.dialogo(origem, atual == null ? "Novo produto" : "Editar produto", formulario, () -> {
            BigDecimal valor = Formato.lerDinheiro(preco.getText());
            int quantidade = Formato.lerInteiro(estoque.getText(), "Estoque");
            int quantidadeMinima = Formato.lerInteiro(minimo.getText(), "Estoque mínimo");
            LocalDate vencimento = Formato.lerData(validade.getText(), "Validade");

            Produto produto = MEDICAMENTO.equals(tipo.getSelectedItem())
                    ? new Medicamento(nome.getText(), fabricante.getText(), valor, quantidade,
                    quantidadeMinima, vencimento, principio.getText(),
                    (Tarja) tarja.getSelectedItem(), generico.isSelected())
                    : new ProdutoGeral(nome.getText(), fabricante.getText(), valor, quantidade,
                    quantidadeMinima, vencimento, categoria.getText());
            if (atual != null) {
                produto.setId(atual.getId());
            }
            servico.salvarProduto(produto);
        });
    }
}
