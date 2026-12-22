package com.futgestorapi.event.application.result;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * {@code notBilled} é o custo do evento menos o que já foi cobrado (o custo inteiro, enquanto nada foi gerado).
 */
public record EventBillingSummaryResult(
        UUID eventId, String title, LocalDate date, BigDecimal totalCost, BigDecimal billed, BigDecimal paid,
        BigDecimal outstanding, BigDecimal notBilled, int chargeCount, int cancelledCount,
        List<EventBillingItemResult> items) {

    public EventBillingSummaryResult {
        items = List.copyOf(items);
    }
}
