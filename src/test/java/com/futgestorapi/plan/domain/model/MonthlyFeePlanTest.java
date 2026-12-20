package com.futgestorapi.plan.domain.model;

import com.futgestorapi.plan.domain.exception.InvalidPlanDataException;
import com.futgestorapi.shared.domain.exception.InvalidPriceException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MonthlyFeePlanTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);
    private static final YearMonth JAN_2027 = YearMonth.of(2027, 1);

    private MonthlyFeePlan newPlan() {
        return MonthlyFeePlan.start(GROUP, Money.of("70"), JAN_2027);
    }

    @Test
    void startSetsTheFirstFee() {
        MonthlyFeePlan plan = newPlan();

        assertThat(plan.feeFor(JAN_2027)).contains(Money.of("70.00"));
        assertThat(plan.feeFor(DEC_2026)).isEmpty();
    }

    @Test
    void feeMustBePositive() {
        assertThatThrownBy(() -> MonthlyFeePlan.start(GROUP, Money.ZERO, JAN_2027))
                .isInstanceOf(InvalidPlanDataException.class);
        assertThatThrownBy(() -> newPlan().adjust(JAN_2027, Money.of("-1"), DEC_2026))
                .isInstanceOf(InvalidPlanDataException.class);
    }

    @Test
    void adjustmentInDecemberRepricesTheMonthsAlreadyGeneratedForTheFuture() {
        MonthlyFeePlan plan = newPlan().adjust(DEC_2026, Money.of("75"), DEC_2026);

        assertThat(plan.feeFor(JAN_2027)).contains(Money.of("75.00"));
        assertThat(plan.feeFor(YearMonth.of(2027, 8))).contains(Money.of("75.00"));
    }

    @Test
    void adjustmentFromALaterMonthKeepsTheEarlierFee() {
        MonthlyFeePlan plan = newPlan().adjust(YearMonth.of(2027, 7), Money.of("80"), DEC_2026);

        assertThat(plan.feeFor(YearMonth.of(2027, 6))).contains(Money.of("70.00"));
        assertThat(plan.feeFor(YearMonth.of(2027, 7))).contains(Money.of("80.00"));
    }

    @Test
    void adjustmentInThePastIsRejected() {
        assertThatThrownBy(() -> newPlan().adjust(YearMonth.of(2026, 10), Money.of("80"), DEC_2026))
                .isInstanceOf(InvalidPriceException.class);
    }
}
