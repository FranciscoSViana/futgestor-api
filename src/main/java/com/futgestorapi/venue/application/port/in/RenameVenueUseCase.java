package com.futgestorapi.venue.application.port.in;

import com.futgestorapi.venue.application.command.RenameVenueCommand;
import com.futgestorapi.venue.application.result.VenueResult;

public interface RenameVenueUseCase {

    VenueResult execute(RenameVenueCommand command);
}
