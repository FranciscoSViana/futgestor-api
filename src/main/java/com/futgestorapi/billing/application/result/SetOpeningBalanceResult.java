package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.OpeningBalanceType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

/**
 * Dívida: {@code chargeId} e {@code referenceMonth} preenchidos, {@code entryId} nulo.
 * Crédito: {@code entryId} preenchido, {@code chargeId} e {@code referenceMonth} nulos.
 */
public record SetOpeningBalanceResult(
        UUID memberId, OpeningBalanceType type, BigDecimal amount, UUID chargeId, UUID entryId,
        YearMonth referenceMonth, LocalDate cutoffDate) {
}
