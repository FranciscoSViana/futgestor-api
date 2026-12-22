package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;
import java.util.UUID;

public record GetEventChargesSummaryCommand(GroupId groupId, UUID eventId, String requestedBy) {

    public GetEventChargesSummaryCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
