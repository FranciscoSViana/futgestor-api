package com.futgestorapi.event.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record EventBillingSummaryResponse(
        UUID eventId, String title, LocalDate date, BigDecimal totalCost, BigDecimal billed, BigDecimal paid,
        BigDecimal outstanding, BigDecimal notBilled, int chargeCount, int cancelledCount,
        List<EventBillingItemResponse> items) {
}
