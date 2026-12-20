package com.futgestorapi.venue.application.command;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;

import java.time.YearMonth;

/**
 * {@code effectiveFrom} nulo significa "a partir do mês atual".
 */
public record CreateVenueCommand(
        GroupId groupId, String name, Money monthlyRent, YearMonth effectiveFrom, String requestedBy) {
}
