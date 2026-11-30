package farmacia.modelo;

/** Classificação simplificada, usada para decidir o que a venda exige. */
public enum Tarja {

    LIVRE("Venda livre", false, false),
    VERMELHA("Tarja vermelha", true, false),
    PRETA("Tarja preta", true, true);

    private final String descricao;
    private final boolean exigeReceita;
    private final boolean exigeCliente;

    Tarja(String descricao, boolean exigeReceita, boolean exigeCliente) {
        this.descricao = descricao;
        this.exigeReceita = exigeReceita;
        this.exigeCliente = exigeCliente;
    }

    public boolean exigeReceita() {
        return exigeReceita;
    }

    public boolean exigeCliente() {
        return exigeCliente;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
