package com.futgestorapi.plan.application.command;

import com.futgestorapi.plan.domain.model.SurchargeExemptionAction;
import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.UUID;

public record ChangeSurchargeExemptionCommand(
        GroupId groupId, SurchargeId surchargeId, UUID memberId, SurchargeExemptionAction action, String requestedBy) {
}
