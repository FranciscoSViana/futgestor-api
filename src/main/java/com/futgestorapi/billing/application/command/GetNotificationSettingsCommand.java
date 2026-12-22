package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

public record GetNotificationSettingsCommand(GroupId groupId, String requestedBy) {

    public GetNotificationSettingsCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
