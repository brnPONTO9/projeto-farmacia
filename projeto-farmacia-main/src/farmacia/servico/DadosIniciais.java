package farmacia.servico;

import farmacia.modelo.Medicamento;
import farmacia.modelo.ProdutoGeral;
import farmacia.modelo.Tarja;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Produtos de exemplo, criados apenas no primeiro uso. */
public final class DadosIniciais {

    private DadosIniciais() {
    }

    public static void popular(FarmaciaService servico) {
        LocalDate hoje = servico.hoje();

        servico.salvarProduto(new Medicamento("Dipirona 500 mg", "Laboratório Exemplo",
                new BigDecimal("8.90"), 50, 10, hoje.plusMonths(18), "Dipirona", Tarja.LIVRE, true));
        servico.salvarProduto(new Medicamento("Paracetamol 750 mg", "Laboratório Exemplo",
                new BigDecimal("12.50"), 40, 10, hoje.plusDays(20), "Paracetamol", Tarja.LIVRE, true));
        servico.salvarProduto(new Medicamento("Amoxicilina 500 mg", "Farma Modelo",
                new BigDecimal("32.40"), 25, 5, hoje.plusMonths(12), "Amoxicilina", Tarja.VERMELHA, true));
        servico.salvarProduto(new Medicamento("Clonazepam 2 mg", "Farma Modelo",
                new BigDecimal("18.75"), 15, 5, hoje.plusMonths(10), "Clonazepam", Tarja.PRETA, false));
        servico.salvarProduto(new ProdutoGeral("Protetor solar FPS 50", "Pele Boa",
                new BigDecimal("54.90"), 4, 5, hoje.plusMonths(24), "Dermocosméticos"));
        servico.salvarProduto(new ProdutoGeral("Escova dental macia", "Sorriso",
                new BigDecimal("7.99"), 60, 10, null, "Higiene"));
    }
}
