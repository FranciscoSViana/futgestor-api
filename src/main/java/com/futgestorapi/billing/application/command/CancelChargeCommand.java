package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;
import java.util.UUID;

public record CancelChargeCommand(GroupId groupId, UUID chargeId, String requestedBy) {

    public CancelChargeCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(chargeId, "chargeId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
