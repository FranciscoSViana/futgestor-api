package com.futgestorapi.venue.application.port.out;

import com.futgestorapi.venue.domain.model.Venue;

public interface SaveVenuePort {

    Venue save(Venue venue);
}
