package com.futgestorapi.venue.application.port.in;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.venue.application.result.VenueResult;
import com.futgestorapi.venue.domain.model.VenueId;

public interface GetVenueUseCase {

    VenueResult execute(GroupId groupId, VenueId venueId);
}
