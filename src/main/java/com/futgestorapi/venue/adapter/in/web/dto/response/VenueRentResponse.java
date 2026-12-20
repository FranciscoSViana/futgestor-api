package com.futgestorapi.venue.adapter.in.web.dto.response;

import java.math.BigDecimal;

/**
 * {@code effectiveFrom} no formato "AAAA-MM".
 */
public record VenueRentResponse(String effectiveFrom, BigDecimal amount) {
}
