package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.ChargeStatus;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * {@code chargeId}, {@code chargeStatus} e {@code chargeOutstanding} ficam nulos quando o pagamento é só crédito.
 */
public record RecordPaymentResult(
        UUID memberId, UUID chargeId, BigDecimal appliedToCharge, BigDecimal addedToCredit,
        ChargeStatus chargeStatus, BigDecimal chargeOutstanding) {
}
