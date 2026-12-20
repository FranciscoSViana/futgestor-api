package com.futgestorapi.venue.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * {@code currentRent} é nulo enquanto nenhum valor de locação está vigente.
 */
public record VenueResponse(
        UUID id, String name, boolean active, BigDecimal currentRent, List<VenueRentResponse> rentHistory) {
}
