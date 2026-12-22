package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.time.Instant;
import java.util.List;

public record NotificationSettingsResponse(
        boolean groupMessageEnabled, boolean individualMessageEnabled, boolean emailEnabled, boolean smsEnabled,
        List<Integer> reminderOffsets, String groupTemplate, String individualTemplate, boolean customized,
        Instant updatedAt, String updatedBy) {
}
