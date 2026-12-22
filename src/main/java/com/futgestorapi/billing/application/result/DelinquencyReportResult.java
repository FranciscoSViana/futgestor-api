package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DelinquencyReportResult(
        LocalDate asOf, BigDecimal totalOutstanding, List<DelinquentMemberResult> members) {

    public DelinquencyReportResult {
        members = List.copyOf(members);
    }
}
