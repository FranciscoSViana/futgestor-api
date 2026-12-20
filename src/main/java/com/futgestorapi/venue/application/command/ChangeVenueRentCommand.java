package com.futgestorapi.venue.application.command;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.venue.domain.model.VenueId;

import java.time.YearMonth;

public record ChangeVenueRentCommand(
        GroupId groupId, VenueId venueId, YearMonth effectiveFrom, Money monthlyRent, String requestedBy) {
}
