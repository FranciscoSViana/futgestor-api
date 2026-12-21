package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.MonthClosureAction;
import com.futgestorapi.billing.domain.model.MonthClosureEvent;

import java.time.Instant;
import java.time.YearMonth;

public record BillingMonthEventResult(
        YearMonth month, MonthClosureAction action, String reason, String performedBy, Instant performedAt) {

    public static BillingMonthEventResult from(MonthClosureEvent event) {
        return new BillingMonthEventResult(
                event.month(), event.action(), event.reason(), event.performedBy(), event.performedAt());
    }
}
