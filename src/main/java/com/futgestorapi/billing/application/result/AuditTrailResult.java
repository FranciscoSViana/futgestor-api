package com.futgestorapi.billing.application.result;

import java.time.LocalDate;
import java.util.List;

public record AuditTrailResult(LocalDate from, LocalDate to, boolean truncated, List<AuditEntryResult> entries) {

    public AuditTrailResult {
        entries = List.copyOf(entries);
    }
}
