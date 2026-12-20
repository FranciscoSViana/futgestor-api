package com.futgestorapi.venue.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class InvalidVenueDataException extends BusinessRuleException {

    public InvalidVenueDataException(String message) {
        super("INVALID_VENUE_DATA", message);
    }
}
