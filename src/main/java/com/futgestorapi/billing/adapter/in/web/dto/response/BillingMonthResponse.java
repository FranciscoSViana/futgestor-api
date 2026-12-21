package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.time.Instant;

public record BillingMonthResponse(String month, String status, Instant changedAt, String changedBy, String reason) {
}
