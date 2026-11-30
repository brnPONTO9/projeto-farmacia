package farmacia.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Venda concluída. O cliente e a receita são nulos quando não informados. */
public record Venda(int id, LocalDateTime dataHora, String cliente, String receita,
                    List<ItemVenda> itens, BigDecimal subtotal,
                    BigDecimal desconto) implements Serializable {

    public Venda {
        itens = List.copyOf(itens);
    }

    public BigDecimal total() {
        return subtotal.subtract(desconto);
    }

    public int quantidadeDeItens() {
        return itens.stream().mapToInt(ItemVenda::quantidade).sum();
    }
}
