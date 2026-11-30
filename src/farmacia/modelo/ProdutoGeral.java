package farmacia.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Higiene, perfumaria e demais itens que não são medicamentos. */
public class ProdutoGeral extends Produto {

    private static final long serialVersionUID = 1L;

    private final String categoria;

    public ProdutoGeral(String nome, String fabricante, BigDecimal preco, int estoque,
                        int estoqueMinimo, LocalDate validade, String categoria) {
        super(nome, fabricante, preco, estoque, estoqueMinimo, validade);
        this.categoria = categoria == null ? "" : categoria.trim();
    }

    @Override
    public String getTipo() {
        return "Produto geral";
    }

    @Override
    public String getDetalhes() {
        return categoria;
    }

    public String getCategoria() {
        return categoria;
    }
}
