package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record CollectionReportResult(
        YearMonth from, YearMonth to, BigDecimal billed, BigDecimal paid, BigDecimal outstanding,
        List<CollectionMonthResult> months) {

    public CollectionReportResult {
        months = List.copyOf(months);
    }
}
