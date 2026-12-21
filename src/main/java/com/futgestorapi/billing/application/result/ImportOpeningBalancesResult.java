package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.util.List;

/**
 * Resumo da importação. Contagens e totais valem para as linhas aceitas; {@code confirmed} só é verdadeiro quando
 * o arquivo era válido e foi gravado.
 */
public record ImportOpeningBalancesResult(
        boolean valid, boolean confirmed, String fileSha256, int rows, int skipped, int debtCount, int creditCount,
        BigDecimal totalDebt, BigDecimal totalCredit, List<ImportRowErrorResult> errors) {

    public ImportOpeningBalancesResult {
        errors = List.copyOf(errors);
    }
}
