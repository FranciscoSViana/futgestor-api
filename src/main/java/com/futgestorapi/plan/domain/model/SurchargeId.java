package com.futgestorapi.plan.domain.model;

import java.util.Objects;
import java.util.UUID;

public record SurchargeId(UUID value) {

    public SurchargeId {
        Objects.requireNonNull(value, "value");
    }

    public static SurchargeId newId() {
        return new SurchargeId(UUID.randomUUID());
    }
}
