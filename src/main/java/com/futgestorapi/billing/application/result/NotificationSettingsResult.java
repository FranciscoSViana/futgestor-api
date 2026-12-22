package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.NotificationSettings;

import java.time.Instant;
import java.util.List;

/**
 * Os modelos vêm já com o texto que será usado (o padrão, se o gestor não definiu um).
 * {@code updatedAt} e {@code updatedBy} só vêm preenchidos depois da primeira gravação.
 */
public record NotificationSettingsResult(
        boolean groupMessageEnabled, boolean individualMessageEnabled, boolean emailEnabled, boolean smsEnabled,
        List<Integer> reminderOffsets, String groupTemplate, String individualTemplate, boolean customized,
        Instant updatedAt, String updatedBy) {

    public NotificationSettingsResult {
        reminderOffsets = List.copyOf(reminderOffsets);
    }

    public static NotificationSettingsResult from(NotificationSettings settings, boolean saved) {
        return new NotificationSettingsResult(
                settings.groupMessageEnabled(), settings.individualMessageEnabled(), settings.emailEnabled(),
                settings.smsEnabled(), settings.offsets().values(), settings.effectiveGroupTemplate(),
                settings.effectiveIndividualTemplate(), saved, saved ? settings.updatedAt() : null,
                saved ? settings.updatedBy() : null);
    }
}
