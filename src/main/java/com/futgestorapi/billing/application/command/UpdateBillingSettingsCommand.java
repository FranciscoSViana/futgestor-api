package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

public record UpdateBillingSettingsCommand(GroupId groupId, int dueDay, String requestedBy) {

    public UpdateBillingSettingsCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
