package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.ChargeStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * {@code adjustsChargeId} só vem preenchido nas cobranças de ajuste.
 */
public record ChargeResult(
        UUID id,
        UUID memberId,
        YearMonth month,
        LocalDate dueDate,
        List<ChargeLineResult> lines,
        BigDecimal total,
        BigDecimal paidAmount,
        BigDecimal outstanding,
        ChargeStatus status,
        UUID adjustsChargeId) {

    public ChargeResult {
        lines = List.copyOf(lines);
    }
}
