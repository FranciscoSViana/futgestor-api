package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Dívida: {@code chargeId} e {@code referenceMonth} ("AAAA-MM") preenchidos. Crédito: {@code entryId} preenchido.
 */
public record SetOpeningBalanceResponse(
        UUID memberId, String type, BigDecimal amount, UUID chargeId, UUID entryId, String referenceMonth,
        LocalDate cutoffDate) {
}
