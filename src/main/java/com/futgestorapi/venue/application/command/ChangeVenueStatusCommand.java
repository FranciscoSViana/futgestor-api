package com.futgestorapi.venue.application.command;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.venue.domain.model.VenueId;
import com.futgestorapi.venue.domain.model.VenueStatusAction;

public record ChangeVenueStatusCommand(
        GroupId groupId, VenueId venueId, VenueStatusAction action, String requestedBy) {
}
