package farmacia.repositorio;

import farmacia.modelo.Cliente;
import farmacia.modelo.Produto;
import farmacia.modelo.Venda;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Tudo o que o sistema grava em disco. */
public class Dados implements Serializable {

    private static final long serialVersionUID = 1L;

    public final List<Produto> produtos = new ArrayList<>();
    public final List<Cliente> clientes = new ArrayList<>();
    public final List<Venda> vendas = new ArrayList<>();

    public int ultimoIdProduto;
    public int ultimoIdCliente;
    public int ultimoIdVenda;
}
