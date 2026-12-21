package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;

/**
 * {@code month} no formato "AAAA-MM".
 */
public record RegenerateMonthChargesResponse(
        String month, int recalculated, int adjustmentsCreated, BigDecimal totalAdjustments, int keptAsIs) {
}
