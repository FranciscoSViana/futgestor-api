package com.futgestorapi.plan.application.result;

import com.futgestorapi.plan.domain.model.Surcharge;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * {@code currentAmount} é o valor vigente no mês informado (nulo se ainda não vale). {@code inactiveFrom} é nulo
 * enquanto o acréscimo não foi inativado.
 */
public record SurchargeResult(
        UUID id,
        String name,
        boolean recurring,
        YearMonth firstMonth,
        YearMonth inactiveFrom,
        boolean deactivated,
        BigDecimal currentAmount,
        List<SurchargePriceResult> amountHistory,
        List<UUID> exemptMembers) {

    public static SurchargeResult from(Surcharge surcharge, YearMonth currentMonth) {
        List<SurchargePriceResult> history = surcharge.amount().entries().stream()
                .map(entry -> new SurchargePriceResult(entry.effectiveFrom(), entry.amount().amount()))
                .toList();
        BigDecimal current =
                surcharge.amount().priceFor(currentMonth).map(money -> money.amount()).orElse(null);
        List<UUID> exempt = surcharge.exemptMembers().stream()
                .sorted(Comparator.comparing(UUID::toString))
                .toList();
        return new SurchargeResult(
                surcharge.id().value(),
                surcharge.name(),
                surcharge.recurring(),
                surcharge.firstMonth(),
                surcharge.inactiveFrom(),
                surcharge.deactivated(),
                current,
                history,
                exempt);
    }
}
