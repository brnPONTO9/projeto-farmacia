package farmacia.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Base de tudo o que a farmácia vende. */
public abstract class Produto implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private final String nome;
    private final String fabricante;
    private final BigDecimal preco;
    private int estoque;
    private final int estoqueMinimo;
    private final LocalDate validade;

    protected Produto(String nome, String fabricante, BigDecimal preco,
                      int estoque, int estoqueMinimo, LocalDate validade) {
        this.nome = nome == null ? "" : nome.trim();
        this.fabricante = fabricante == null ? "" : fabricante.trim();
        this.preco = preco;
        this.estoque = estoque;
        this.estoqueMinimo = estoqueMinimo;
        this.validade = validade;
    }

    /** Nome do tipo exibido nas telas. */
    public abstract String getTipo();

    /** Informação complementar exibida nas telas. */
    public abstract String getDetalhes();

    public boolean exigeReceita() {
        return false;
    }

    public boolean exigeCliente() {
        return false;
    }

    /** O produto ainda pode ser vendido no próprio dia da validade. */
    public boolean estaVencido(LocalDate hoje) {
        return validade != null && validade.isBefore(hoje);
    }

    public boolean estaComEstoqueBaixo() {
        return estoque <= estoqueMinimo;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public String getFabricante() {
        return fabricante;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public int getEstoque() {
        return estoque;
    }

    public void setEstoque(int estoque) {
        this.estoque = estoque;
    }

    public int getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public LocalDate getValidade() {
        return validade;
    }

    @Override
    public String toString() {
        return nome;
    }
}
