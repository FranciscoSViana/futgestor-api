package com.futgestorapi.venue.application.port.in;

import com.futgestorapi.venue.application.command.ChangeVenueRentCommand;
import com.futgestorapi.venue.application.result.VenueResult;

public interface ChangeVenueRentUseCase {

    VenueResult execute(ChangeVenueRentCommand command);
}
