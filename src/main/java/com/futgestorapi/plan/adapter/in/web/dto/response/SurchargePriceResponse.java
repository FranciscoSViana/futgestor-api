package com.futgestorapi.plan.adapter.in.web.dto.response;

import java.math.BigDecimal;

/**
 * {@code effectiveFrom} no formato "AAAA-MM".
 */
public record SurchargePriceResponse(String effectiveFrom, BigDecimal amount) {
}
