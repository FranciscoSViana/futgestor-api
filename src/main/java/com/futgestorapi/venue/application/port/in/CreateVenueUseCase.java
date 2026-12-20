package com.futgestorapi.venue.application.port.in;

import com.futgestorapi.venue.application.command.CreateVenueCommand;
import com.futgestorapi.venue.application.result.VenueResult;

public interface CreateVenueUseCase {

    VenueResult execute(CreateVenueCommand command);
}
