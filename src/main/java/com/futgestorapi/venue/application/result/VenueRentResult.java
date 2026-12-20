package com.futgestorapi.venue.application.result;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Um valor de locação e o mês a partir do qual ele vale.
 */
public record VenueRentResult(YearMonth effectiveFrom, BigDecimal amount) {
}
