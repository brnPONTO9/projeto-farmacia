package farmacia.ui;

import farmacia.servico.FarmaciaService;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import java.awt.Dimension;

public class JanelaPrincipal extends JFrame {

    private static final long serialVersionUID = 1L;

    public JanelaPrincipal(FarmaciaService servico) {
        super("Sistema de Farmácia");
        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Vendas", new PainelVendas(servico));
        abas.addTab("Produtos", new PainelProdutos(servico));
        abas.addTab("Clientes", new PainelClientes(servico));
        abas.addTab("Relatórios", new PainelRelatorios(servico));
        abas.addChangeListener(e -> ((Atualizavel) abas.getSelectedComponent()).atualizar());

        setContentPane(abas);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 560));
        setSize(1040, 660);
        setLocationRelativeTo(null);
    }
}
