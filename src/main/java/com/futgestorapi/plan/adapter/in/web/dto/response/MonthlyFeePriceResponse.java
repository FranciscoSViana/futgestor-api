package com.futgestorapi.plan.adapter.in.web.dto.response;

import java.math.BigDecimal;

/**
 * {@code effectiveFrom} no formato "AAAA-MM".
 */
public record MonthlyFeePriceResponse(String effectiveFrom, BigDecimal amount) {
}
