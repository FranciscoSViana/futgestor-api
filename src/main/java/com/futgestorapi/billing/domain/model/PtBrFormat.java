package com.futgestorapi.billing.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatação pt-BR para os arquivos exportados. Nunca devolve {@code null}.
 */
public final class PtBrFormat {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM/yyyy");

    private PtBrFormat() {
    }

    /**
     * Número com 2 casas e vírgula, sem separador de milhar (bom para planilha): 1410,00.
     */
    public static String plain(BigDecimal value) {
        return value == null ? "" : value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    /**
     * Moeda para leitura humana: R$ 1.410,00 (negativo: -R$ 10,00).
     */
    public static String currency(BigDecimal value) {
        if (value == null) {
            return "";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator('.');
        BigDecimal scaled = value.setScale(2, RoundingMode.HALF_UP);
        String digits = new DecimalFormat("#,##0.00", symbols).format(scaled.abs());
        return (scaled.signum() < 0 ? "-" : "") + "R$ " + digits;
    }

    public static String date(LocalDate value) {
        return value == null ? "" : value.format(DATE);
    }

    public static String month(YearMonth value) {
        return value == null ? "" : value.format(MONTH);
    }
}
