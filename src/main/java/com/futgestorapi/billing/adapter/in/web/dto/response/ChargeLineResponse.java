package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;

/**
 * {@code kind}: MONTHLY_FEE, SURCHARGE ou ADJUSTMENT.
 */
public record ChargeLineResponse(String kind, String description, BigDecimal amount) {
}
