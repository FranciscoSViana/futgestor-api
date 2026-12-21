package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * {@code chargeId}, {@code chargeStatus} e {@code chargeOutstanding} ficam nulos quando o valor foi só crédito.
 */
public record RecordPaymentResponse(
        UUID memberId, UUID chargeId, BigDecimal appliedToCharge, BigDecimal addedToCredit,
        String chargeStatus, BigDecimal chargeOutstanding) {
}
