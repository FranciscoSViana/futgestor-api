package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * {@code month} no formato "AAAA-MM".
 */
public record StatementChargeResponse(
        UUID id, String month, LocalDate dueDate, BigDecimal total, BigDecimal paidAmount,
        BigDecimal outstanding, String status, boolean adjustment) {
}
