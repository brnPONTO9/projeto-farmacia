package farmacia.ui;

import farmacia.servico.RegraNegocioException;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/** Conversão entre o texto das telas e os valores do sistema. */
final class Formato {

    private static final DateTimeFormatter DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private Formato() {
    }

    static String dinheiro(BigDecimal valor) {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(Locale.ROOT);
        simbolos.setDecimalSeparator(',');
        simbolos.setGroupingSeparator('.');
        return "R$ " + new DecimalFormat("#,##0.00", simbolos).format(valor);
    }

    static String data(LocalDate data) {
        return data == null ? "" : DATA.format(data);
    }

    static String dataHora(LocalDateTime dataHora) {
        return DATA_HORA.format(dataHora);
    }

    /** Aceita "12,50", "1.234,56" e "12.50". */
    static BigDecimal lerDinheiro(String texto) {
        String limpo = texto.replace("R$", "").trim();
        if (limpo.contains(",")) {
            limpo = limpo.replace(".", "").replace(',', '.');
        }
        if (!limpo.matches("\\d{1,9}(\\.\\d{1,2})?")) {
            throw new RegraNegocioException("Preço inválido. Use o formato 12,50.");
        }
        return new BigDecimal(limpo).setScale(2);
    }

    static int lerInteiro(String texto, String campo) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new RegraNegocioException("Informe um número inteiro em \"" + campo + "\".");
        }
    }

    /** Campo em branco devolve {@code null}. */
    static LocalDate lerData(String texto, String campo) {
        if (texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim(), DATA);
        } catch (DateTimeParseException e) {
            throw new RegraNegocioException("Data inválida em \"" + campo + "\". Use dd/mm/aaaa.");
        }
    }
}
