package com.futgestorapi.shared.domain.model;

import com.futgestorapi.shared.domain.exception.InvalidPriceException;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PriceScheduleOnwardsTest {

    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);

    private static YearMonth month(int year, int month) {
        return YearMonth.of(year, month);
    }

    @Test
    void adjustmentInDecemberRepricesJanuaryThatWasAlreadyScheduled() {
        PriceSchedule schedule = PriceSchedule.empty()
                .withPriceFrom(month(2027, 1), Money.of("70"), DEC_2026)
                .withPriceFromOnwards(DEC_2026, Money.of("75"), DEC_2026);

        assertThat(schedule.priceFor(month(2027, 1))).contains(Money.of("75"));
        assertThat(schedule.priceFor(month(2026, 12))).contains(Money.of("75"));
    }

    @Test
    void adjustmentSupersedesScheduledFutureChanges() {
        PriceSchedule schedule = PriceSchedule.empty()
                .withPriceFrom(month(2027, 1), Money.of("70"), DEC_2026)
                .withPriceFrom(month(2027, 7), Money.of("80"), DEC_2026)
                .withPriceFromOnwards(DEC_2026, Money.of("75"), DEC_2026);

        assertThat(schedule.priceFor(month(2027, 7))).contains(Money.of("75"));
        assertThat(schedule.entries()).hasSize(1);
    }

    @Test
    void earlierHistoryIsKept() {
        PriceSchedule schedule = PriceSchedule.empty()
                .withPriceFrom(month(2026, 1), Money.of("70"), DEC_2026)
                .withPriceFromOnwards(DEC_2026, Money.of("80"), DEC_2026)
                .withPriceFromOnwards(month(2027, 7), Money.of("85"), DEC_2026);

        assertThat(schedule.priceFor(month(2026, 11))).contains(Money.of("70"));
        assertThat(schedule.priceFor(month(2027, 6))).contains(Money.of("80"));
        assertThat(schedule.priceFor(month(2027, 7))).contains(Money.of("85"));
    }

    @Test
    void pastMonthsAreRejectedButTheFirstValueCanStartAnywhere() {
        PriceSchedule schedule = PriceSchedule.empty().withPriceFromOnwards(month(2026, 9), Money.of("70"), DEC_2026);

        assertThat(schedule.priceFor(month(2026, 9))).contains(Money.of("70"));
        assertThatThrownBy(() -> schedule.withPriceFromOnwards(month(2026, 10), Money.of("80"), DEC_2026))
                .isInstanceOf(InvalidPriceException.class);
    }
}
