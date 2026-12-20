package com.futgestorapi.shared.adapter.in.web.mapper;

import java.time.YearMonth;

/**
 * Converte o mês trafegado como texto ({@code "2027-01"}) de e para {@link YearMonth}.
 */
public final class YearMonthWebMapper {

    /**
     * Padrão aceito nos DTOs de entrada: ano com 4 dígitos, hífen e mês de 01 a 12.
     */
    public static final String PATTERN = "^\\d{4}-(0[1-9]|1[0-2])$";

    private YearMonthWebMapper() {
    }

    public static YearMonth parse(String text) {
        return text == null ? null : YearMonth.parse(text);
    }

    public static String format(YearMonth month) {
        return month == null ? null : month.toString();
    }
}
