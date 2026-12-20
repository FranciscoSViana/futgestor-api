package com.futgestorapi.plan.application.command;

import com.futgestorapi.plan.domain.model.ExemptionId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;

/**
 * {@code until} é o último mês isento.
 */
public record EndFeeExemptionCommand(GroupId groupId, ExemptionId exemptionId, YearMonth until, String requestedBy) {
}
