package com.futgestorapi.event.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public enum EventType {
    BARBECUE,
    MATCH,
    SOCIAL,
    OTHER;

    public static EventType parse(String raw) {
        if (raw != null) {
            for (EventType type : values()) {
                if (type.name().equalsIgnoreCase(raw.trim())) {
                    return type;
                }
            }
        }
        throw new BusinessRuleException("EVENT_TYPE_INVALID",
                "Tipo de evento inválido. Use BARBECUE, MATCH, SOCIAL ou OTHER.");
    }
}
