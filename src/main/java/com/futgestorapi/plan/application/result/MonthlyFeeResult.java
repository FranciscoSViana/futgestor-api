package com.futgestorapi.plan.application.result;

import com.futgestorapi.plan.domain.model.MonthlyFeePlan;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/**
 * {@code currentFee} é o valor vigente no mês informado (nulo se ainda não há mensalidade vigente).
 */
public record MonthlyFeeResult(BigDecimal currentFee, List<MonthlyFeePriceResult> history) {

    public static MonthlyFeeResult empty() {
        return new MonthlyFeeResult(null, List.of());
    }

    public static MonthlyFeeResult from(MonthlyFeePlan plan, YearMonth currentMonth) {
        List<MonthlyFeePriceResult> history = plan.fee().entries().stream()
                .map(entry -> new MonthlyFeePriceResult(entry.effectiveFrom(), entry.amount().amount()))
                .toList();
        BigDecimal current = plan.feeFor(currentMonth).map(money -> money.amount()).orElse(null);
        return new MonthlyFeeResult(current, history);
    }
}
