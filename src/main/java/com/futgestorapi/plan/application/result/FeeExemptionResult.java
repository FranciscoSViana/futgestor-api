package com.futgestorapi.plan.application.result;

import com.futgestorapi.plan.domain.model.MemberFeeExemption;

import java.time.YearMonth;
import java.util.UUID;

/**
 * {@code activeNow} indica se a isenção vale no mês informado. {@code until} nulo = sem data de fim.
 */
public record FeeExemptionResult(
        UUID id, UUID memberId, YearMonth from, YearMonth until, String reason, boolean activeNow) {

    public static FeeExemptionResult from(MemberFeeExemption exemption, YearMonth currentMonth) {
        return new FeeExemptionResult(
                exemption.id().value(),
                exemption.memberId(),
                exemption.from(),
                exemption.until(),
                exemption.reason(),
                exemption.appliesTo(currentMonth));
    }
}
