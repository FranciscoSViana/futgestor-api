package com.futgestorapi.plan.domain.model;

import java.util.Objects;
import java.util.UUID;

public record ExemptionId(UUID value) {

    public ExemptionId {
        Objects.requireNonNull(value, "value");
    }

    public static ExemptionId newId() {
        return new ExemptionId(UUID.randomUUID());
    }
}
