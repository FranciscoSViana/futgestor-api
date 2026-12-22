package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Cobranças ativas de um evento e a contagem das canceladas (que não entram nos valores).
 */
public record EventChargesSummaryResult(
        UUID eventId, int chargeCount, int cancelledCount, BigDecimal billed, BigDecimal paid,
        BigDecimal outstanding, List<EventChargeItemResult> items) {

    public EventChargesSummaryResult {
        items = List.copyOf(items);
    }
}
