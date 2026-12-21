package com.futgestorapi.billing.application.result;

import java.util.List;

/**
 * {@code months} traz só os meses que já tiveram fechamento ou reabertura; os demais estão abertos.
 */
public record BillingMonthsResult(List<BillingMonthResult> months, List<BillingMonthEventResult> history) {

    public BillingMonthsResult {
        months = List.copyOf(months);
        history = List.copyOf(history);
    }
}
