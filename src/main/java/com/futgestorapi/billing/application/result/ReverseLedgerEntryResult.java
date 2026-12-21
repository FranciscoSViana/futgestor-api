package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.ChargeStatus;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * {@code chargeId}, {@code chargeStatus} e {@code chargeOutstanding} ficam nulos quando o estorno é de crédito.
 */
public record ReverseLedgerEntryResult(
        UUID reversalId, UUID reversedEntryId, UUID memberId, BigDecimal amount,
        UUID chargeId, ChargeStatus chargeStatus, BigDecimal chargeOutstanding) {
}
