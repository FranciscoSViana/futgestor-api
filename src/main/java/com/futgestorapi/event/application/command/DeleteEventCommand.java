package com.futgestorapi.event.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;
import java.util.UUID;

public record DeleteEventCommand(GroupId groupId, UUID eventId, String requestedBy) {

    public DeleteEventCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
