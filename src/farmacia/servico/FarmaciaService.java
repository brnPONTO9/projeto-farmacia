package farmacia.servico;

import farmacia.modelo.Cliente;
import farmacia.modelo.Cpf;
import farmacia.modelo.ItemVenda;
import farmacia.modelo.Medicamento;
import farmacia.modelo.Produto;
import farmacia.modelo.ProdutoGeral;
import farmacia.modelo.Venda;
import farmacia.repositorio.Dados;
import farmacia.repositorio.Repositorio;
import farmacia.repositorio.RepositorioException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Regras de negócio. As telas só conversam com esta classe. */
public class FarmaciaService {

    public static final int IDADE_DESCONTO = 60;
    public static final int PERCENTUAL_DESCONTO = 10;
    public static final int DIAS_ALERTA_VALIDADE = 30;

    private final Repositorio repositorio;
    private final Clock relogio;
    private Dados dados;

    public FarmaciaService(Repositorio repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
        this.dados = repositorio.carregar();
    }

    public LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    // ---------- Produtos ----------

    public List<Produto> produtos() {
        return dados.produtos.stream()
                .sorted(Comparator.comparing(Produto::getNome, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Procura o termo no nome, no fabricante e nos detalhes do produto. */
    public List<Produto> buscarProdutos(String termo) {
        String procurado = minusculas(termo).trim();
        return produtos().stream()
                .filter(p -> minusculas(p.getNome() + " " + p.getFabricante() + " " + p.getDetalhes())
                        .contains(procurado))
                .toList();
    }

    public Produto produto(int id) {
        return dados.produtos.stream()
                .filter(p -> p.getId() == id)
                .findFirst()
                .orElseThrow(() -> new RegraNegocioException("Produto não encontrado."));
    }

    /** Cadastra quando o id é zero; caso contrário substitui o produto existente. */
    public void salvarProduto(Produto produto) {
        validar(produto);
        if (produto.getId() != 0) {
            produto(produto.getId());
        }
        gravar(() -> {
            if (produto.getId() == 0) {
                produto.setId(++dados.ultimoIdProduto);
            } else {
                dados.produtos.removeIf(p -> p.getId() == produto.getId());
            }
            dados.produtos.add(produto);
        });
    }

    public void removerProduto(int id) {
        Produto produto = produto(id);
        gravar(() -> dados.produtos.remove(produto));
    }

    public void registrarEntrada(int produtoId, int quantidade) {
        Produto produto = produto(produtoId);
        exigir(quantidade > 0, "A quantidade de entrada deve ser maior que zero.");
        exigir((long) produto.getEstoque() + quantidade <= Integer.MAX_VALUE, "Quantidade grande demais.");
        gravar(() -> produto.setEstoque(produto.getEstoque() + quantidade));
    }

    public List<Produto> produtosComEstoqueBaixo() {
        return produtos().stream().filter(Produto::estaComEstoqueBaixo).toList();
    }

    /** Produtos vencidos ou que vencem nos próximos dias. */
    public List<Produto> produtosVencendo(int dias) {
        LocalDate limite = hoje().plusDays(dias);
        return produtos().stream()
                .filter(p -> p.getValidade() != null && !p.getValidade().isAfter(limite))
                .sorted(Comparator.comparing(Produto::getValidade))
                .toList();
    }

    // ---------- Clientes ----------

    public List<Cliente> clientes() {
        return dados.clientes.stream()
                .sorted(Comparator.comparing(Cliente::getNome, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public Cliente cliente(int id) {
        return dados.clientes.stream()
                .filter(c -> c.getId() == id)
                .findFirst()
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado."));
    }

    public void salvarCliente(Cliente cliente) {
        validar(cliente);
        if (cliente.getId() != 0) {
            cliente(cliente.getId());
        }
        gravar(() -> {
            if (cliente.getId() == 0) {
                cliente.setId(++dados.ultimoIdCliente);
            } else {
                dados.clientes.removeIf(c -> c.getId() == cliente.getId());
            }
            dados.clientes.add(cliente);
        });
    }

    public void removerCliente(int id) {
        Cliente cliente = cliente(id);
        gravar(() -> dados.clientes.remove(cliente));
    }

    // ---------- Vendas ----------

    /**
     * Confere estoque e validade e calcula os valores, sem alterar nada.
     *
     * @param clienteId id do cliente ou {@code null} para consumidor não identificado
     */
    public Orcamento orcar(List<ItemCarrinho> carrinho, Integer clienteId) {
        exigir(!carrinho.isEmpty(), "O carrinho está vazio.");
        Cliente cliente = clienteId == null ? null : cliente(clienteId);

        List<ItemVenda> itens = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO.setScale(2);
        for (Map.Entry<Integer, Integer> linha : somarPorProduto(carrinho).entrySet()) {
            Produto produto = produto(linha.getKey());
            int quantidade = linha.getValue();
            exigir(!produto.estaVencido(hoje()),
                    "O produto \"" + produto.getNome() + "\" está vencido e não pode ser vendido.");
            exigir(quantidade <= produto.getEstoque(),
                    "Estoque insuficiente de \"" + produto.getNome() + "\". Disponível: "
                            + produto.getEstoque() + ".");
            ItemVenda item = new ItemVenda(produto.getId(), produto.getNome(), quantidade, produto.getPreco());
            itens.add(item);
            subtotal = subtotal.add(item.subtotal());
        }
        return new Orcamento(itens, subtotal, desconto(subtotal, cliente));
    }

    /** Conclui a venda, baixa o estoque e grava tudo de uma vez. */
    public Venda registrarVenda(List<ItemCarrinho> carrinho, Integer clienteId, String receita) {
        Orcamento orcamento = orcar(carrinho, clienteId);
        Cliente cliente = clienteId == null ? null : cliente(clienteId);
        String numeroReceita = receita == null || receita.isBlank() ? null : receita.trim();

        for (ItemVenda item : orcamento.itens()) {
            Produto produto = produto(item.produtoId());
            exigir(!produto.exigeReceita() || numeroReceita != null,
                    "\"" + produto.getNome() + "\" exige receita. Informe o número da receita.");
            exigir(!produto.exigeCliente() || cliente != null,
                    "\"" + produto.getNome() + "\" é controlado. Selecione um cliente cadastrado.");
        }

        gravar(() -> {
            for (ItemVenda item : orcamento.itens()) {
                Produto produto = produto(item.produtoId());
                produto.setEstoque(produto.getEstoque() - item.quantidade());
            }
            dados.vendas.add(new Venda(++dados.ultimoIdVenda, LocalDateTime.now(relogio),
                    cliente == null ? null : cliente.toString(), numeroReceita,
                    orcamento.itens(), orcamento.subtotal(), orcamento.desconto()));
        });
        return dados.vendas.get(dados.vendas.size() - 1);
    }

    /** Vendas da mais recente para a mais antiga. */
    public List<Venda> vendas() {
        List<Venda> copia = new ArrayList<>(dados.vendas);
        copia.sort(Comparator.comparingInt(Venda::id).reversed());
        return copia;
    }

    public BigDecimal totalVendidoHoje() {
        return somar(dados.vendas.stream()
                .filter(v -> v.dataHora().toLocalDate().equals(hoje()))
                .toList());
    }

    public BigDecimal totalVendido() {
        return somar(dados.vendas);
    }

    // ---------- Apoio ----------

    private static BigDecimal somar(List<Venda> vendas) {
        return vendas.stream().map(Venda::total).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    private BigDecimal desconto(BigDecimal subtotal, Cliente cliente) {
        if (cliente == null || cliente.idadeEm(hoje()) < IDADE_DESCONTO) {
            return BigDecimal.ZERO.setScale(2);
        }
        return subtotal.multiply(BigDecimal.valueOf(PERCENTUAL_DESCONTO))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private static Map<Integer, Integer> somarPorProduto(List<ItemCarrinho> carrinho) {
        Map<Integer, Integer> quantidades = new LinkedHashMap<>();
        for (ItemCarrinho item : carrinho) {
            exigir(item.quantidade() > 0, "A quantidade deve ser maior que zero.");
            long soma = (long) quantidades.getOrDefault(item.produtoId(), 0) + item.quantidade();
            exigir(soma <= Integer.MAX_VALUE, "Quantidade grande demais.");
            quantidades.put(item.produtoId(), (int) soma);
        }
        return quantidades;
    }

    private void validar(Produto produto) {
        exigir(!produto.getNome().isEmpty(), "Informe o nome do produto.");
        exigir(!produto.getFabricante().isEmpty(), "Informe o fabricante.");
        exigir(produto.getPreco() != null && produto.getPreco().signum() > 0,
                "O preço deve ser maior que zero.");
        exigir(produto.getPreco().scale() <= 2, "O preço aceita no máximo duas casas decimais.");
        exigir(produto.getEstoque() >= 0, "O estoque não pode ser negativo.");
        exigir(produto.getEstoqueMinimo() >= 0, "O estoque mínimo não pode ser negativo.");
        if (produto instanceof Medicamento medicamento) {
            exigir(!medicamento.getPrincipioAtivo().isEmpty(), "Informe o princípio ativo.");
            exigir(medicamento.getTarja() != null, "Informe a tarja.");
            exigir(medicamento.getValidade() != null, "Medicamentos precisam de data de validade.");
        } else if (produto instanceof ProdutoGeral geral) {
            exigir(!geral.getCategoria().isEmpty(), "Informe a categoria.");
        }
    }

    private void validar(Cliente cliente) {
        exigir(!cliente.getNome().isEmpty(), "Informe o nome do cliente.");
        exigir(Cpf.valido(cliente.getCpf()), "CPF inválido.");
        exigir(cliente.getNascimento() != null, "Informe a data de nascimento.");
        exigir(!cliente.getNascimento().isAfter(hoje()), "A data de nascimento não pode estar no futuro.");
        exigir(dados.clientes.stream()
                        .noneMatch(c -> c.getId() != cliente.getId() && c.getCpf().equals(cliente.getCpf())),
                "Já existe um cliente com este CPF.");
    }

    /** Aplica a alteração e salva; se não der para salvar, volta ao que está no disco. */
    private void gravar(Runnable alteracao) {
        alteracao.run();
        try {
            repositorio.salvar(dados);
        } catch (RepositorioException e) {
            dados = repositorio.carregar();
            throw e;
        }
    }

    private static String minusculas(String texto) {
        return texto == null ? "" : texto.toLowerCase(Locale.ROOT);
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new RegraNegocioException(mensagem);
        }
    }
}
