package com.futgestorapi.plan.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.UUID;

/**
 * {@code from} nulo = mês atual; {@code until} nulo = sem data de fim.
 */
public record GrantFeeExemptionCommand(
        GroupId groupId, UUID memberId, YearMonth from, YearMonth until, String reason, String requestedBy) {
}
