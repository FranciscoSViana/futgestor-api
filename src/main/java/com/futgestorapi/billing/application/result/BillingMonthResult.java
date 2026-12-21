package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.MonthClosure;
import com.futgestorapi.billing.domain.model.MonthClosureStatus;

import java.time.Instant;
import java.time.YearMonth;

public record BillingMonthResult(
        YearMonth month, MonthClosureStatus status, Instant changedAt, String changedBy, String reason) {

    public static BillingMonthResult from(MonthClosure closure) {
        return new BillingMonthResult(
                closure.month(), closure.status(), closure.changedAt(), closure.changedBy(), closure.reason());
    }
}
