package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;

/**
 * {@code month} no formato "AAAA-MM".
 */
public record GenerateMonthChargesResponse(String month, int created, int alreadyIssued, BigDecimal totalCreated) {
}
