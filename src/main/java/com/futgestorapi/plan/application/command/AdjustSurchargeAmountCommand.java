package com.futgestorapi.plan.application.command;

import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;

import java.time.YearMonth;

/**
 * {@code effectiveFrom} nulo = mês atual.
 */
public record AdjustSurchargeAmountCommand(
        GroupId groupId, SurchargeId surchargeId, YearMonth effectiveFrom, Money amount, String requestedBy) {
}
