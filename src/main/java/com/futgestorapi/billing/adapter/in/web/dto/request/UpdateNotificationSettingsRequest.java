package com.futgestorapi.billing.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * {@code reminderOffsets}: dias em relação ao vencimento (negativo = antes). Modelo em branco volta ao padrão.
 */
public record UpdateNotificationSettingsRequest(
        @NotNull Boolean groupMessageEnabled,
        @NotNull Boolean individualMessageEnabled,
        @NotNull Boolean emailEnabled,
        @NotNull Boolean smsEnabled,
        @NotNull @Size(min = 1, max = 6) List<@NotNull Integer> reminderOffsets,
        @Size(max = 1000) String groupTemplate,
        @Size(max = 1000) String individualTemplate) {
}
