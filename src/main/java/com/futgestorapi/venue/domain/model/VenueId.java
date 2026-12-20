package com.futgestorapi.venue.domain.model;

import java.util.Objects;
import java.util.UUID;

public record VenueId(UUID value) {

    public VenueId {
        Objects.requireNonNull(value, "value");
    }

    public static VenueId newId() {
        return new VenueId(UUID.randomUUID());
    }
}
