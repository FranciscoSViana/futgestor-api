package com.futgestorapi.event.application.result;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Rateio calculado, na ordem alfabética dos participantes. Isentos (peso 0) não aparecem.
 */
public record EventSplitResult(
        UUID eventId, String title, LocalDate date, BigDecimal totalCost, List<EventShareResult> shares) {

    public EventSplitResult {
        shares = List.copyOf(shares);
    }
}
