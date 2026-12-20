package com.futgestorapi.plan.domain.model;

import com.futgestorapi.plan.domain.exception.InvalidPlanDataException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.domain.model.PriceSchedule;

import java.time.YearMonth;
import java.util.Objects;
import java.util.Optional;

/**
 * Mensalidade do grupo, com histórico de reajustes.
 */
public record MonthlyFeePlan(GroupId groupId, PriceSchedule fee) {

    public MonthlyFeePlan {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(fee, "fee");
    }

    public static MonthlyFeePlan start(GroupId groupId, Money amount, YearMonth from) {
        requirePositive(amount);
        Objects.requireNonNull(from, "from");
        return new MonthlyFeePlan(groupId, PriceSchedule.empty().withPriceFrom(from, amount, from));
    }

    public MonthlyFeePlan adjust(YearMonth from, Money amount, YearMonth currentMonth) {
        requirePositive(amount);
        return new MonthlyFeePlan(groupId, fee.withPriceFromOnwards(from, amount, currentMonth));
    }

    public Optional<Money> feeFor(YearMonth month) {
        return fee.priceFor(month);
    }

    private static void requirePositive(Money amount) {
        if (amount == null || !amount.isPositive()) {
            throw new InvalidPlanDataException("A mensalidade deve ser maior que zero.");
        }
    }
}
