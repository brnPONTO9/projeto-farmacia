package farmacia.servico;

import farmacia.modelo.ItemVenda;

import java.math.BigDecimal;
import java.util.List;

/** Valores de um carrinho antes de a venda ser confirmada. */
public record Orcamento(List<ItemVenda> itens, BigDecimal subtotal, BigDecimal desconto) {

    public BigDecimal total() {
        return subtotal.subtract(desconto);
    }
}
