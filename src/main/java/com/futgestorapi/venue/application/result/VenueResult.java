package com.futgestorapi.venue.application.result;

import com.futgestorapi.venue.domain.model.Venue;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * {@code currentRent} é o valor vigente no mês informado (nulo se ainda não há valor vigente).
 */
public record VenueResult(
        UUID id, String name, boolean active, BigDecimal currentRent, List<VenueRentResult> rentHistory) {

    public static VenueResult from(Venue venue, YearMonth currentMonth) {
        List<VenueRentResult> history = venue.rent().entries().stream()
                .map(entry -> new VenueRentResult(entry.effectiveFrom(), entry.amount().amount()))
                .toList();
        BigDecimal current = venue.rent().priceFor(currentMonth).map(money -> money.amount()).orElse(null);
        return new VenueResult(venue.id().value(), venue.name(), venue.active(), current, history);
    }
}
