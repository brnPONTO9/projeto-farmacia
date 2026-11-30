package farmacia.ui;

import farmacia.modelo.Cliente;
import farmacia.modelo.Cpf;
import farmacia.servico.FarmaciaService;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.time.LocalDate;
import java.util.List;

class PainelClientes extends JPanel implements Atualizavel {

    private static final long serialVersionUID = 1L;

    private final transient FarmaciaService servico;
    private transient List<Cliente> lista = List.of();

    private final ModeloTabela modelo = new ModeloTabela(
            new String[]{"Código", "Nome", "CPF", "Telefone", "Nascimento", "Idade"},
            Integer.class, String.class, String.class, String.class, LocalDate.class, Integer.class);
    private final JTable tabela = new JTable(modelo);

    PainelClientes(FarmaciaService servico) {
        super(new BorderLayout(8, 8));
        this.servico = servico;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        Ui.configurar(tabela);
        add(Ui.rolagem(tabela), BorderLayout.CENTER);
        add(Ui.linha(Ui.botao("Novo", this::novo),
                Ui.botao("Editar", this::editar),
                Ui.botao("Excluir", this::excluir)), BorderLayout.SOUTH);
        atualizar();
    }

    @Override
    public void atualizar() {
        lista = servico.clientes();
        modelo.setRowCount(0);
        for (Cliente c : lista) {
            modelo.addRow(new Object[]{c.getId(), c.getNome(), Cpf.formatar(c.getCpf()),
                    c.getTelefone(), c.getNascimento(), c.idadeEm(servico.hoje())});
        }
    }

    private void novo() {
        abrir(this, null);
        atualizar();
    }

    private void editar() {
        Ui.executar(this, () -> abrir(this, selecionado()));
        atualizar();
    }

    private void excluir() {
        Ui.executar(this, () -> {
            Cliente cliente = selecionado();
            if (Ui.confirmar(this, "Excluir o cliente \"" + cliente.getNome() + "\"?")) {
                servico.removerCliente(cliente.getId());
            }
        });
        atualizar();
    }

    private Cliente selecionado() {
        return lista.get(Ui.selecionada(tabela));
    }

    private void abrir(Component origem, Cliente atual) {
        JTextField nome = new JTextField(28);
        JTextField cpf = new JTextField();
        JTextField telefone = new JTextField();
        JTextField nascimento = new JTextField();
        if (atual != null) {
            nome.setText(atual.getNome());
            cpf.setText(Cpf.formatar(atual.getCpf()));
            telefone.setText(atual.getTelefone());
            nascimento.setText(Formato.data(atual.getNascimento()));
        }

        JPanel formulario = Ui.formulario();
        Ui.campo(formulario, "Nome:", nome);
        Ui.campo(formulario, "CPF:", cpf);
        Ui.campo(formulario, "Telefone:", telefone);
        Ui.campo(formulario, "Nascimento (dd/mm/aaaa):", nascimento);

        Ui.dialogo(origem, atual == null ? "Novo cliente" : "Editar cliente", formulario, () -> {
            Cliente cliente = new Cliente(nome.getText(), cpf.getText(), telefone.getText(),
                    Formato.lerData(nascimento.getText(), "Nascimento"));
            if (atual != null) {
                cliente.setId(atual.getId());
            }
            servico.salvarCliente(cliente);
        });
    }
}
