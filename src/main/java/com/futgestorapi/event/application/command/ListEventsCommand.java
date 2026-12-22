package com.futgestorapi.event.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

public record ListEventsCommand(GroupId groupId, String requestedBy) {

    public ListEventsCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
