package farmacia.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Medicamento extends Produto {

    private static final long serialVersionUID = 1L;

    private final String principioAtivo;
    private final Tarja tarja;
    private final boolean generico;

    public Medicamento(String nome, String fabricante, BigDecimal preco, int estoque,
                       int estoqueMinimo, LocalDate validade,
                       String principioAtivo, Tarja tarja, boolean generico) {
        super(nome, fabricante, preco, estoque, estoqueMinimo, validade);
        this.principioAtivo = principioAtivo == null ? "" : principioAtivo.trim();
        this.tarja = tarja;
        this.generico = generico;
    }

    @Override
    public String getTipo() {
        return "Medicamento";
    }

    @Override
    public String getDetalhes() {
        return principioAtivo + " | " + tarja + (generico ? " | Genérico" : "");
    }

    @Override
    public boolean exigeReceita() {
        return tarja.exigeReceita();
    }

    @Override
    public boolean exigeCliente() {
        return tarja.exigeCliente();
    }

    public String getPrincipioAtivo() {
        return principioAtivo;
    }

    public Tarja getTarja() {
        return tarja;
    }

    public boolean isGenerico() {
        return generico;
    }
}
