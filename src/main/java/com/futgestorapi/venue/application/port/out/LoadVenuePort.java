package com.futgestorapi.venue.application.port.out;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.venue.domain.model.Venue;
import com.futgestorapi.venue.domain.model.VenueId;

import java.util.Optional;

public interface LoadVenuePort {

    Optional<Venue> findByIdAndGroup(VenueId id, GroupId groupId);
}
