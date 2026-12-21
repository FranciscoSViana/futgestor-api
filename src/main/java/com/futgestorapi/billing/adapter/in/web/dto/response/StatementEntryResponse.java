package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * {@code kind}: PAYMENT, REVERSAL ou CREDIT_APPLICATION. {@code signedAmount} é negativo só no estorno.
 */
public record StatementEntryResponse(
        UUID id, String kind, BigDecimal amount, BigDecimal signedAmount, LocalDate occurredOn,
        String method, String note, UUID chargeId, UUID reversesEntryId) {
}
