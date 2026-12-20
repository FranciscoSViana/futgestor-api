package com.futgestorapi.venue.application.command;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.venue.domain.model.VenueId;

public record RenameVenueCommand(GroupId groupId, VenueId venueId, String name, String requestedBy) {
}
