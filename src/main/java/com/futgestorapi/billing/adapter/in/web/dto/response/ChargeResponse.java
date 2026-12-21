package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * {@code month} no formato "AAAA-MM". {@code adjustsChargeId} só vem preenchido nas cobranças de ajuste.
 */
public record ChargeResponse(
        UUID id,
        UUID memberId,
        String month,
        LocalDate dueDate,
        List<ChargeLineResponse> lines,
        BigDecimal total,
        BigDecimal paidAmount,
        BigDecimal outstanding,
        String status,
        UUID adjustsChargeId) {
}
