package farmacia.repositorio;

public interface Repositorio {

    /** Indica se já existem dados gravados. */
    boolean existe();

    /** Devolve os dados gravados, ou um conjunto vazio no primeiro uso. */
    Dados carregar();

    void salvar(Dados dados);
}
