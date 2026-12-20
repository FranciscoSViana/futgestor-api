package com.futgestorapi.venue.domain.exception;

import com.futgestorapi.shared.domain.exception.NotFoundException;

public class VenueNotFoundException extends NotFoundException {

    public VenueNotFoundException() {
        super("VENUE_NOT_FOUND", "Quadra não encontrada.");
    }
}
