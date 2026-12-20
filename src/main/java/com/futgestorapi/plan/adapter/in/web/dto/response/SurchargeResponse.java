package com.futgestorapi.plan.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Meses no formato "AAAA-MM"; {@code inactiveFrom} e {@code currentAmount} podem ser nulos.
 */
public record SurchargeResponse(
        UUID id,
        String name,
        boolean recurring,
        String firstMonth,
        String inactiveFrom,
        boolean deactivated,
        BigDecimal currentAmount,
        List<SurchargePriceResponse> amountHistory,
        List<UUID> exemptMembers) {
}
