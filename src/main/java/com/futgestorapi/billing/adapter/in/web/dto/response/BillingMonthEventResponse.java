package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.time.Instant;

public record BillingMonthEventResponse(
        String month, String action, String reason, String performedBy, Instant performedAt) {
}
