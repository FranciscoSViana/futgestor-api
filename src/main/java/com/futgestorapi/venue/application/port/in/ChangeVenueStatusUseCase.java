package com.futgestorapi.venue.application.port.in;

import com.futgestorapi.venue.application.command.ChangeVenueStatusCommand;
import com.futgestorapi.venue.application.result.VenueResult;

public interface ChangeVenueStatusUseCase {

    VenueResult execute(ChangeVenueStatusCommand command);
}
