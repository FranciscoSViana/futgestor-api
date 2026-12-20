package com.futgestorapi.plan.application.command;

import com.futgestorapi.plan.domain.model.MidMonthEntryRule;
import com.futgestorapi.shared.domain.model.GroupId;

public record UpdateFeePolicyCommand(
        GroupId groupId,
        boolean goalkeeperExempt,
        boolean onLeaveCharged,
        MidMonthEntryRule midMonthEntry,
        String requestedBy) {
}
