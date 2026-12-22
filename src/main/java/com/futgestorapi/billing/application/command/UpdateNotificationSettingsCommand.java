package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;
import java.util.Objects;

/**
 * Modelo em branco ou nulo volta ao texto padrão.
 */
public record UpdateNotificationSettingsCommand(
        GroupId groupId, boolean groupMessageEnabled, boolean individualMessageEnabled, boolean emailEnabled,
        boolean smsEnabled, List<Integer> reminderOffsets, String groupTemplate, String individualTemplate,
        String requestedBy) {

    public UpdateNotificationSettingsCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
