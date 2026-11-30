package farmacia.ui;

import farmacia.modelo.Produto;
import farmacia.modelo.Venda;
import farmacia.servico.FarmaciaService;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

class PainelRelatorios extends JPanel implements Atualizavel {

    private static final long serialVersionUID = 1L;

    private final transient FarmaciaService servico;
    private transient List<Venda> vendas = List.of();

    private final JLabel resumo = new JLabel();
    private final ModeloTabela alertas = new ModeloTabela(
            new String[]{"Produto", "Situação", "Estoque", "Mínimo", "Validade"},
            String.class, String.class, Integer.class, Integer.class, LocalDate.class);
    private final ModeloTabela historico = new ModeloTabela(
            new String[]{"Nº", "Data", "Cliente", "Unidades", "Desconto", "Total"},
            Integer.class, LocalDateTime.class, String.class, Integer.class,
            BigDecimal.class, BigDecimal.class);
    private final JTable tabelaHistorico = new JTable(historico);

    PainelRelatorios(FarmaciaService servico) {
        super(new BorderLayout(8, 8));
        this.servico = servico;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JTable tabelaAlertas = new JTable(alertas);
        Ui.configurar(tabelaAlertas);
        Ui.configurar(tabelaHistorico);
        tabelaHistorico.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evento) {
                if (evento.getClickCount() == 2 && tabelaHistorico.getSelectedRow() >= 0) {
                    verComprovante();
                }
            }
        });

        resumo.setFont(resumo.getFont().deriveFont(Font.BOLD, 15f));
        JPanel doHistorico = secao("Histórico de vendas", Ui.rolagem(tabelaHistorico));
        doHistorico.add(Ui.linha(Ui.botao("Ver comprovante", this::verComprovante)), BorderLayout.SOUTH);

        JSplitPane divisao = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                secao("Alertas de estoque e validade", Ui.rolagem(tabelaAlertas)), doHistorico);
        divisao.setResizeWeight(0.45);
        divisao.setBorder(null);

        add(Ui.linha(resumo), BorderLayout.NORTH);
        add(divisao, BorderLayout.CENTER);
        atualizar();
    }

    @Override
    public void atualizar() {
        vendas = servico.vendas();
        resumo.setText("Vendido hoje: " + Formato.dinheiro(servico.totalVendidoHoje())
                + "     Total geral: " + Formato.dinheiro(servico.totalVendido())
                + "     Vendas: " + vendas.size());

        Set<Produto> comAlerta = new LinkedHashSet<>(
                servico.produtosVencendo(FarmaciaService.DIAS_ALERTA_VALIDADE));
        comAlerta.addAll(servico.produtosComEstoqueBaixo());
        alertas.setRowCount(0);
        for (Produto p : comAlerta) {
            alertas.addRow(new Object[]{p.getNome(), situacao(p), p.getEstoque(),
                    p.getEstoqueMinimo(), p.getValidade()});
        }

        historico.setRowCount(0);
        for (Venda v : vendas) {
            historico.addRow(new Object[]{v.id(), v.dataHora(),
                    v.cliente() == null ? "Não identificado" : v.cliente(),
                    v.quantidadeDeItens(), v.desconto(), v.total()});
        }
    }

    private String situacao(Produto produto) {
        LocalDate hoje = servico.hoje();
        List<String> motivos = new ArrayList<>();
        if (produto.estaVencido(hoje)) {
            motivos.add("Vencido");
        } else if (produto.getValidade() != null && !produto.getValidade()
                .isAfter(hoje.plusDays(FarmaciaService.DIAS_ALERTA_VALIDADE))) {
            motivos.add("Vence em até " + FarmaciaService.DIAS_ALERTA_VALIDADE + " dias");
        }
        if (produto.estaComEstoqueBaixo()) {
            motivos.add("Estoque baixo");
        }
        return String.join(" e ", motivos);
    }

    private void verComprovante() {
        Ui.executar(this, () -> Comprovante.mostrar(this, vendas.get(Ui.selecionada(tabelaHistorico))));
    }

    private static JPanel secao(String titulo, JComponent conteudo) {
        JPanel painel = new JPanel(new BorderLayout());
        painel.setBorder(BorderFactory.createTitledBorder(titulo));
        painel.add(conteudo, BorderLayout.CENTER);
        return painel;
    }
}
