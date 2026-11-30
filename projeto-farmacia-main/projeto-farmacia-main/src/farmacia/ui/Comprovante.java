package farmacia.ui;

import farmacia.modelo.ItemVenda;
import farmacia.modelo.Venda;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.Component;
import java.awt.Font;

final class Comprovante {

    private Comprovante() {
    }

    static String texto(Venda venda) {
        StringBuilder texto = new StringBuilder();
        texto.append("FARMÁCIA - COMPROVANTE DE VENDA (sem valor fiscal)\n\n");
        texto.append("Venda nº ").append(venda.id()).append('\n');
        texto.append("Data: ").append(Formato.dataHora(venda.dataHora())).append('\n');
        texto.append("Cliente: ")
                .append(venda.cliente() == null ? "Consumidor não identificado" : venda.cliente())
                .append('\n');
        if (venda.receita() != null) {
            texto.append("Receita: ").append(venda.receita()).append('\n');
        }
        texto.append('\n');
        for (ItemVenda item : venda.itens()) {
            texto.append(item.nomeProduto()).append('\n');
            texto.append("   ").append(item.quantidade()).append(" x ")
                    .append(Formato.dinheiro(item.precoUnitario())).append(" = ")
                    .append(Formato.dinheiro(item.subtotal())).append('\n');
        }
        texto.append('\n');
        texto.append("Subtotal: ").append(Formato.dinheiro(venda.subtotal())).append('\n');
        texto.append("Desconto: ").append(Formato.dinheiro(venda.desconto())).append('\n');
        texto.append("TOTAL:    ").append(Formato.dinheiro(venda.total())).append('\n');
        return texto.toString();
    }

    static void mostrar(Component origem, Venda venda) {
        JTextArea area = new JTextArea(texto(venda), 18, 56);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setCaretPosition(0);
        JOptionPane.showMessageDialog(origem, new JScrollPane(area), "Comprovante",
                JOptionPane.PLAIN_MESSAGE);
    }
}
