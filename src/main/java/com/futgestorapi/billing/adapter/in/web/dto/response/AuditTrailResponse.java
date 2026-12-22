package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.time.LocalDate;
import java.util.List;

public record AuditTrailResponse(LocalDate from, LocalDate to, boolean truncated, List<AuditEntryResponse> entries) {
}
