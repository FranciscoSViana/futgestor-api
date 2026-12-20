package com.futgestorapi.venue.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class InvalidVenueStateException extends BusinessRuleException {

    public InvalidVenueStateException(String message) {
        super("INVALID_VENUE_STATE", message);
    }
}
