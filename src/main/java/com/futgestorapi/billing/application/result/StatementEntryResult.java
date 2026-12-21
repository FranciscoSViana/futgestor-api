package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.LedgerEntryKind;
import com.futgestorapi.billing.domain.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record StatementEntryResult(
        UUID id, LedgerEntryKind kind, BigDecimal amount, BigDecimal signedAmount, LocalDate occurredOn,
        PaymentMethod method, String note, UUID chargeId, UUID reversesEntryId) {
}
