package farmacia;

import farmacia.modelo.Cliente;
import farmacia.modelo.Cpf;
import farmacia.modelo.Medicamento;
import farmacia.modelo.Produto;
import farmacia.modelo.ProdutoGeral;
import farmacia.modelo.Tarja;
import farmacia.modelo.Venda;
import farmacia.repositorio.Dados;
import farmacia.repositorio.Repositorio;
import farmacia.repositorio.RepositorioArquivo;
import farmacia.repositorio.RepositorioException;
import farmacia.servico.DadosIniciais;
import farmacia.servico.FarmaciaService;
import farmacia.servico.ItemCarrinho;
import farmacia.servico.Orcamento;
import farmacia.servico.RegraNegocioException;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/** Testes das regras de negócio, sem bibliotecas externas. */
public final class Testes {

    private static final Clock RELOGIO =
            Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate HOJE = LocalDate.of(2026, 6, 15);
    private static final String CPF = "529.982.247-25";

    private static int aprovados;
    private static int reprovados;

    private Testes() {
    }

    private interface Teste {
        void executar() throws Exception;
    }

    public static void main(String[] args) {
        testar("CPF: aceita válido e recusa inválido", () -> {
            verificar(Cpf.valido(CPF));
            verificar(!Cpf.valido("529.982.247-24"));
            verificar(!Cpf.valido("111.111.111-11"));
            verificar(!Cpf.valido("123"));
            verificar(Cpf.formatar("52998224725").equals(CPF));
        });

        testar("Venda baixa o estoque e soma os itens", () -> {
            FarmaciaService s = servico();
            int id = produto(s, "10.00", 10, HOJE.plusYears(1), Tarja.LIVRE);
            Venda venda = s.registrarVenda(List.of(new ItemCarrinho(id, 3)), null, "");
            verificar(venda.total().equals(new BigDecimal("30.00")));
            verificar(venda.receita() == null);
            verificar(s.produto(id).getEstoque() == 7);
            verificar(s.totalVendidoHoje().equals(new BigDecimal("30.00")));
        });

        testar("Itens repetidos são somados ao conferir o estoque", () -> {
            FarmaciaService s = servico();
            int id = produto(s, "10.00", 5, HOJE.plusYears(1), Tarja.LIVRE);
            recusa(() -> s.registrarVenda(
                    List.of(new ItemCarrinho(id, 3), new ItemCarrinho(id, 3)), null, null));
            verificar(s.produto(id).getEstoque() == 5);
            verificar(s.vendas().isEmpty());
        });

        testar("Venda recusada não altera nenhum item", () -> {
            FarmaciaService s = servico();
            int bom = produto(s, "10.00", 5, HOJE.plusYears(1), Tarja.LIVRE);
            int semEstoque = produto(s, "10.00", 0, HOJE.plusYears(1), Tarja.LIVRE);
            recusa(() -> s.registrarVenda(
                    List.of(new ItemCarrinho(bom, 1), new ItemCarrinho(semEstoque, 1)), null, null));
            verificar(s.produto(bom).getEstoque() == 5);
        });

        testar("Carrinho vazio e quantidade zero são recusados", () -> {
            FarmaciaService s = servico();
            int id = produto(s, "10.00", 5, HOJE.plusYears(1), Tarja.LIVRE);
            recusa(() -> s.orcar(List.of(), null));
            recusa(() -> s.orcar(List.of(new ItemCarrinho(id, 0)), null));
            recusa(() -> s.orcar(List.of(new ItemCarrinho(id, -1)), null));
        });

        testar("Produto vencido não é vendido; no dia da validade ainda é", () -> {
            FarmaciaService s = servico();
            int vencido = produto(s, "10.00", 5, HOJE.minusDays(1), Tarja.LIVRE);
            int venceHoje = produto(s, "10.00", 5, HOJE, Tarja.LIVRE);
            recusa(() -> s.registrarVenda(List.of(new ItemCarrinho(vencido, 1)), null, null));
            s.registrarVenda(List.of(new ItemCarrinho(venceHoje, 1)), null, null);
        });

        testar("Tarja vermelha exige receita", () -> {
            FarmaciaService s = servico();
            int id = produto(s, "10.00", 5, HOJE.plusYears(1), Tarja.VERMELHA);
            recusa(() -> s.registrarVenda(List.of(new ItemCarrinho(id, 1)), null, "  "));
            s.registrarVenda(List.of(new ItemCarrinho(id, 1)), null, "REC-1");
        });

        testar("Tarja preta exige receita e cliente", () -> {
            FarmaciaService s = servico();
            int id = produto(s, "10.00", 5, HOJE.plusYears(1), Tarja.PRETA);
            int cliente = cliente(s, HOJE.minusYears(30));
            recusa(() -> s.registrarVenda(List.of(new ItemCarrinho(id, 1)), null, "REC-1"));
            recusa(() -> s.registrarVenda(List.of(new ItemCarrinho(id, 1)), cliente, null));
            s.registrarVenda(List.of(new ItemCarrinho(id, 1)), cliente, "REC-1");
        });

        testar("Desconto de 10% a partir dos 60 anos", () -> {
            FarmaciaService s = servico();
            int id = produto(s, "10.05", 5, HOJE.plusYears(1), Tarja.LIVRE);
            int idoso = cliente(s, HOJE.minusYears(60));
            Orcamento comDesconto = s.orcar(List.of(new ItemCarrinho(id, 1)), idoso);
            verificar(comDesconto.desconto().equals(new BigDecimal("1.01")));
            verificar(comDesconto.total().equals(new BigDecimal("9.04")));

            FarmaciaService outro = servico();
            int item = produto(outro, "10.00", 5, HOJE.plusYears(1), Tarja.LIVRE);
            int quase = cliente(outro, HOJE.minusYears(60).plusDays(1));
            verificar(outro.orcar(List.of(new ItemCarrinho(item, 1)), quase).desconto().signum() == 0);
        });

        testar("Cadastro de produto valida os campos", () -> {
            FarmaciaService s = servico();
            recusa(() -> produto(s, "0.00", 1, HOJE, Tarja.LIVRE));
            recusa(() -> produto(s, "1.00", -1, HOJE, Tarja.LIVRE));
            recusa(() -> produto(s, "1.00", 1, null, Tarja.LIVRE));
            recusa(() -> s.salvarProduto(new ProdutoGeral(" ", "F", BigDecimal.ONE, 1, 1, null, "C")));
            verificar(s.produtos().isEmpty());
        });

        testar("Cadastro de cliente recusa CPF repetido ou data futura", () -> {
            FarmaciaService s = servico();
            cliente(s, HOJE.minusYears(20));
            recusa(() -> cliente(s, HOJE.minusYears(20)));
            recusa(() -> s.salvarCliente(new Cliente("A", "11144477735", "", HOJE.plusDays(1))));
        });

        testar("Edição mantém o código; entrada soma estoque", () -> {
            FarmaciaService s = servico();
            int id = produto(s, "10.00", 5, HOJE.plusYears(1), Tarja.LIVRE);
            Produto novo = new ProdutoGeral("Novo nome", "F", BigDecimal.ONE, 5, 1, null, "C");
            novo.setId(id);
            s.salvarProduto(novo);
            s.registrarEntrada(id, 4);
            verificar(s.produtos().size() == 1);
            verificar(s.produto(id).getNome().equals("Novo nome"));
            verificar(s.produto(id).getEstoque() == 9);
            recusa(() -> s.registrarEntrada(id, 0));
        });

        testar("Alertas de estoque baixo e validade próxima", () -> {
            FarmaciaService s = servico();
            produto(s, "10.00", 1, HOJE.plusDays(30), Tarja.LIVRE);
            produto(s, "10.00", 50, HOJE.plusDays(31), Tarja.LIVRE);
            verificar(s.produtosVencendo(30).size() == 1);
            verificar(s.produtosComEstoqueBaixo().size() == 1);
        });

        testar("Dados continuam após reabrir; excluir produto preserva o histórico", () -> {
            Path arquivo = temporario();
            FarmaciaService s = new FarmaciaService(new RepositorioArquivo(arquivo), RELOGIO);
            int id = produto(s, "10.00", 5, HOJE.plusYears(1), Tarja.LIVRE);
            int cliente = cliente(s, HOJE.minusYears(70));
            s.registrarVenda(List.of(new ItemCarrinho(id, 2)), cliente, null);
            s.removerProduto(id);

            FarmaciaService reaberto = new FarmaciaService(new RepositorioArquivo(arquivo), RELOGIO);
            verificar(reaberto.produtos().isEmpty());
            verificar(reaberto.clientes().size() == 1);
            verificar(reaberto.vendas().get(0).itens().get(0).nomeProduto().equals("Remédio"));
            verificar(reaberto.totalVendido().equals(new BigDecimal("18.00")));
            verificar(produto(reaberto, "1.00", 1, HOJE, Tarja.LIVRE) == id + 1);
        });

        testar("Falha ao salvar desfaz a alteração", () -> {
            RepositorioArquivo real = new RepositorioArquivo(temporario());
            boolean[] falhar = {false};
            Repositorio instavel = new Repositorio() {
                public boolean existe() {
                    return real.existe();
                }

                public Dados carregar() {
                    return real.carregar();
                }

                public void salvar(Dados dados) {
                    if (falhar[0]) {
                        throw new RepositorioException("disco cheio", null);
                    }
                    real.salvar(dados);
                }
            };
            FarmaciaService s = new FarmaciaService(instavel, RELOGIO);
            int id = produto(s, "10.00", 5, HOJE.plusYears(1), Tarja.LIVRE);
            falhar[0] = true;
            try {
                s.registrarVenda(List.of(new ItemCarrinho(id, 2)), null, null);
                throw new AssertionError("deveria ter falhado");
            } catch (RepositorioException esperado) {
                verificar(s.produto(id).getEstoque() == 5);
                verificar(s.vendas().isEmpty());
            }
        });

        testar("Arquivo corrompido gera erro e não é sobrescrito", () -> {
            Path arquivo = temporario();
            Files.writeString(arquivo, "lixo");
            try {
                new FarmaciaService(new RepositorioArquivo(arquivo), RELOGIO);
                throw new AssertionError("deveria ter falhado");
            } catch (RepositorioException esperado) {
                verificar(Files.readString(arquivo).equals("lixo"));
            }
        });

        testar("Dados de exemplo são válidos", () -> {
            FarmaciaService s = servico();
            DadosIniciais.popular(s);
            verificar(s.produtos().size() == 6);
        });

        System.out.println();
        System.out.println(aprovados + " aprovados, " + reprovados + " reprovados");
        System.exit(reprovados == 0 ? 0 : 1);
    }

    private static void testar(String nome, Teste teste) {
        try {
            teste.executar();
            aprovados++;
            System.out.println("[OK]    " + nome);
        } catch (Exception | AssertionError e) {
            reprovados++;
            System.out.println("[FALHA] " + nome + " -> " + e);
        }
    }

    private static void verificar(boolean condicao) {
        if (!condicao) {
            throw new AssertionError("condição falsa na linha "
                    + new Throwable().getStackTrace()[1].getLineNumber());
        }
    }

    private static void recusa(Runnable acao) {
        try {
            acao.run();
        } catch (RegraNegocioException esperado) {
            return;
        }
        throw new AssertionError("a operação deveria ter sido recusada");
    }

    private static Path temporario() throws IOException {
        Path pasta = Files.createTempDirectory("farmacia-teste");
        pasta.toFile().deleteOnExit();
        Path arquivo = pasta.resolve("dados.dat");
        arquivo.toFile().deleteOnExit();
        return arquivo;
    }

    private static FarmaciaService servico() throws IOException {
        return new FarmaciaService(new RepositorioArquivo(temporario()), RELOGIO);
    }

    private static int produto(FarmaciaService s, String preco, int estoque,
                               LocalDate validade, Tarja tarja) {
        Produto produto = new Medicamento("Remédio", "Fabricante", new BigDecimal(preco),
                estoque, 2, validade, "Substância", tarja, false);
        s.salvarProduto(produto);
        return produto.getId();
    }

    private static int cliente(FarmaciaService s, LocalDate nascimento) {
        Cliente cliente = new Cliente("Pessoa de Teste", CPF, "", nascimento);
        s.salvarCliente(cliente);
        return cliente.getId();
    }
}
