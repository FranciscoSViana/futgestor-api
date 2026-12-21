package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.ChargeStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

public record StatementChargeResult(
        UUID id, YearMonth month, LocalDate dueDate, BigDecimal total, BigDecimal paidAmount,
        BigDecimal outstanding, ChargeStatus status, boolean adjustment) {
}
