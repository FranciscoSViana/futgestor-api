package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public enum NotificationScope {
    GROUP,
    INDIVIDUAL,
    ALL;

    /**
     * Texto vazio vale {@link #ALL}.
     */
    public static NotificationScope parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return ALL;
        }
        for (NotificationScope scope : values()) {
            if (scope.name().equalsIgnoreCase(raw.trim())) {
                return scope;
            }
        }
        throw new BusinessRuleException("NOTIFICATION_SCOPE_INVALID", "Escopo inválido. Use GROUP, INDIVIDUAL ou ALL.");
    }
}
