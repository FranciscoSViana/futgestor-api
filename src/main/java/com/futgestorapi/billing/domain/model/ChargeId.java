package com.futgestorapi.billing.domain.model;

import java.util.Objects;
import java.util.UUID;

public record ChargeId(UUID value) {

    public ChargeId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static ChargeId newId() {
        return new ChargeId(UUID.randomUUID());
    }
}
