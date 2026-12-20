package com.futgestorapi.shared.domain.model;

import com.futgestorapi.shared.domain.exception.InvalidPriceException;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PriceScheduleTest {

    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);

    private static YearMonth month(int year, int month) {
        return YearMonth.of(year, month);
    }

    @Test
    void emptyScheduleHasNoPrice() {
        assertThat(PriceSchedule.empty().isEmpty()).isTrue();
        assertThat(PriceSchedule.empty().priceFor(DEC_2026)).isEmpty();
    }

    @Test
    void firstPriceCanStartInAnyMonthEvenInThePast() {
        PriceSchedule schedule = PriceSchedule.empty().withPriceFrom(month(2026, 9), Money.of("70"), DEC_2026);

        assertThat(schedule.priceFor(month(2026, 9))).contains(Money.of("70"));
    }

    @Test
    void priceForPicksTheLatestEntryNotAfterTheMonth() {
        PriceSchedule schedule = PriceSchedule.empty()
                .withPriceFrom(month(2027, 1), Money.of("70"), DEC_2026)
                .withPriceFrom(month(2027, 7), Money.of("80"), DEC_2026);

        assertThat(schedule.priceFor(month(2026, 12))).isEmpty();
        assertThat(schedule.priceFor(month(2027, 1))).contains(Money.of("70"));
        assertThat(schedule.priceFor(month(2027, 6))).contains(Money.of("70"));
        assertThat(schedule.priceFor(month(2027, 7))).contains(Money.of("80"));
        assertThat(schedule.priceFor(month(2028, 1))).contains(Money.of("80"));
    }

    @Test
    void adjustmentStartingInTheCurrentMonthKeepsTheHistory() {
        PriceSchedule schedule = PriceSchedule.empty()
                .withPriceFrom(month(2026, 1), Money.of("70"), DEC_2026)
                .withPriceFrom(month(2026, 12), Money.of("80"), DEC_2026);

        assertThat(schedule.priceFor(month(2026, 11))).contains(Money.of("70"));
        assertThat(schedule.priceFor(month(2026, 12))).contains(Money.of("80"));
        assertThat(schedule.priceFor(month(2027, 3))).contains(Money.of("80"));
    }

    @Test
    void adjustmentInThePastIsRejected() {
        PriceSchedule schedule = PriceSchedule.empty().withPriceFrom(month(2026, 1), Money.of("70"), DEC_2026);

        assertThatThrownBy(() -> schedule.withPriceFrom(month(2026, 6), Money.of("80"), DEC_2026))
                .isInstanceOf(InvalidPriceException.class);
    }

    @Test
    void sameMonthReplacesTheEntry() {
        PriceSchedule schedule = PriceSchedule.empty()
                .withPriceFrom(month(2026, 1), Money.of("70"), DEC_2026)
                .withPriceFrom(month(2027, 3), Money.of("80"), DEC_2026)
                .withPriceFrom(month(2027, 3), Money.of("90"), DEC_2026);

        assertThat(schedule.entries()).hasSize(2);
        assertThat(schedule.priceFor(month(2027, 3))).contains(Money.of("90"));
    }

    @Test
    void entriesStayOrderedWhateverTheInsertionOrder() {
        PriceSchedule schedule = PriceSchedule.empty()
                .withPriceFrom(month(2026, 1), Money.of("70"), DEC_2026)
                .withPriceFrom(month(2027, 9), Money.of("90"), DEC_2026)
                .withPriceFrom(month(2027, 3), Money.of("80"), DEC_2026);

        assertThat(schedule.entries()).extracting(PriceSchedule.Entry::effectiveFrom)
                .containsExactly(month(2026, 1), month(2027, 3), month(2027, 9));
    }

    @Test
    void negativePriceIsRejectedButZeroIsAllowed() {
        assertThatThrownBy(() -> PriceSchedule.empty().withPriceFrom(month(2027, 1), Money.of("-1"), DEC_2026))
                .isInstanceOf(InvalidPriceException.class);

        assertThat(PriceSchedule.empty().withPriceFrom(month(2027, 1), Money.ZERO, DEC_2026)
                .priceFor(month(2027, 1))).contains(Money.ZERO);
    }

    @Test
    void adjustmentDoesNotMutateTheOriginalSchedule() {
        PriceSchedule original = PriceSchedule.empty().withPriceFrom(month(2026, 1), Money.of("70"), DEC_2026);

        original.withPriceFrom(month(2027, 1), Money.of("80"), DEC_2026);

        assertThat(original.entries()).hasSize(1);
    }
}
