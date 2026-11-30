package farmacia.modelo;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Linha de uma venda. Guarda nome e preço do momento da venda, para o histórico
 * não mudar quando o produto for editado ou excluído.
 */
public record ItemVenda(int produtoId, String nomeProduto, int quantidade,
                        BigDecimal precoUnitario) implements Serializable {

    public BigDecimal subtotal() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade));
    }
}
