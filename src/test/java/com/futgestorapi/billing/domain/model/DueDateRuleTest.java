package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DueDateRuleTest {

    @Test
    void usesTheDayWhenTheMonthHasIt() {
        assertThat(DueDateRule.dueDate(YearMonth.of(2027, 1), 10)).isEqualTo(LocalDate.of(2027, 1, 10));
        assertThat(DueDateRule.dueDate(YearMonth.of(2027, 1), 31)).isEqualTo(LocalDate.of(2027, 1, 31));
    }

    @Test
    void shortMonthsClampToTheLastDay() {
        assertThat(DueDateRule.dueDate(YearMonth.of(2027, 2), 31)).isEqualTo(LocalDate.of(2027, 2, 28));
        assertThat(DueDateRule.dueDate(YearMonth.of(2028, 2), 30)).isEqualTo(LocalDate.of(2028, 2, 29));
        assertThat(DueDateRule.dueDate(YearMonth.of(2027, 4), 31)).isEqualTo(LocalDate.of(2027, 4, 30));
    }

    @Test
    void rejectsDaysOutsideTheRange() {
        assertThatThrownBy(() -> DueDateRule.dueDate(YearMonth.of(2027, 1), 0))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> DueDateRule.dueDate(YearMonth.of(2027, 1), 32))
                .isInstanceOf(InvalidChargeDataException.class);
    }
}
