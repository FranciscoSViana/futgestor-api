package com.futgestorapi.event.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;
import java.util.UUID;

public record PreviewEventSplitCommand(GroupId groupId, UUID eventId, String requestedBy) {

    public PreviewEventSplitCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
