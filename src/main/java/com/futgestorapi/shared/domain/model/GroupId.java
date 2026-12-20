package com.futgestorapi.shared.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Identificador de um grupo (tenant). Todo dado de negócio pertence a exatamente um grupo.
 */
public record GroupId(UUID value) {

    public GroupId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static GroupId of(String raw) {
        return new GroupId(UUID.fromString(raw));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
