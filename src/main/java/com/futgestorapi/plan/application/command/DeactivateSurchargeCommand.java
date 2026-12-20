package com.futgestorapi.plan.application.command;

import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;

/**
 * {@code fromMonth} é o primeiro mês em que o acréscimo deixa de valer; nulo = mês atual.
 */
public record DeactivateSurchargeCommand(
        GroupId groupId, SurchargeId surchargeId, YearMonth fromMonth, String requestedBy) {
}
