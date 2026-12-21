package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * {@code recalculated}: cobranças sem pagamento atualizadas. {@code adjustmentsCreated}: cobranças de ajuste novas,
 * somando {@code totalAdjustments}. {@code keptAsIs}: todas as demais, inalteradas.
 */
public record RegenerateMonthChargesResult(
        YearMonth month, int recalculated, int adjustmentsCreated, BigDecimal totalAdjustments, int keptAsIs) {
}
