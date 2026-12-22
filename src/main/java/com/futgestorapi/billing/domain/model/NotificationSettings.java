package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.Instant;
import java.util.Objects;

/**
 * Canais ligados e regras de lembrete de um grupo. E-mail e SMS só guardam a escolha por enquanto.
 * Modelo nulo significa "usar o padrão".
 */
public record NotificationSettings(
        GroupId groupId,
        boolean groupMessageEnabled,
        boolean individualMessageEnabled,
        boolean emailEnabled,
        boolean smsEnabled,
        ReminderOffsets offsets,
        String groupTemplate,
        String individualTemplate,
        Instant updatedAt,
        String updatedBy) {

    public NotificationSettings {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(offsets, "offsets");
        Objects.requireNonNull(updatedAt, "updatedAt");
        Objects.requireNonNull(updatedBy, "updatedBy");
        groupTemplate = MessageTemplates.normalizeGroup(groupTemplate);
        individualTemplate = MessageTemplates.normalizeIndividual(individualTemplate);
    }

    public static NotificationSettings defaults(GroupId groupId) {
        return new NotificationSettings(
                groupId, true, false, false, false, ReminderOffsets.DEFAULT, null, null, Instant.EPOCH, "sistema");
    }

    public String effectiveGroupTemplate() {
        return groupTemplate != null ? groupTemplate : MessageTemplates.DEFAULT_GROUP;
    }

    public String effectiveIndividualTemplate() {
        return individualTemplate != null ? individualTemplate : MessageTemplates.DEFAULT_INDIVIDUAL;
    }
}
