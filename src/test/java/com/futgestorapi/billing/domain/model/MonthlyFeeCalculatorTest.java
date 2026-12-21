package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MonthlyFeeCalculatorTest {

    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);
    private static final BigDecimal FEE = new BigDecimal("70.00");

    @Test
    void billableDaysCoverBeforeDuringAndAfterTheMonth() {
        assertThat(MonthlyFeeCalculator.billableDays(LocalDate.of(2005, 3, 12), DECEMBER)).isEqualTo(31);
        assertThat(MonthlyFeeCalculator.billableDays(LocalDate.of(2026, 12, 1), DECEMBER)).isEqualTo(31);
        assertThat(MonthlyFeeCalculator.billableDays(LocalDate.of(2026, 12, 16), DECEMBER)).isEqualTo(16);
        assertThat(MonthlyFeeCalculator.billableDays(LocalDate.of(2026, 12, 31), DECEMBER)).isEqualTo(1);
        assertThat(MonthlyFeeCalculator.billableDays(LocalDate.of(2027, 1, 5), DECEMBER)).isZero();
    }

    @Test
    void fullChargesTheWholeFeeRegardlessOfDays() {
        assertThat(MonthlyFeeCalculator.amountFor(FEE, MonthTreatment.FULL, 16, 31)).isEqualByComparingTo("70.00");
    }

    @Test
    void exemptChargesNothing() {
        assertThat(MonthlyFeeCalculator.amountFor(FEE, MonthTreatment.EXEMPT, 31, 31)).isEqualByComparingTo("0.00");
    }

    @Test
    void proratedRoundsHalfUpToCents() {
        // 70 x 16 / 31 = 36,129... -> 36,13
        assertThat(MonthlyFeeCalculator.amountFor(FEE, MonthTreatment.PRORATED, 16, 31))
                .isEqualByComparingTo("36.13");
        assertThat(MonthlyFeeCalculator.amountFor(FEE, MonthTreatment.PRORATED, 31, 31))
                .isEqualByComparingTo("70.00");
        assertThat(MonthlyFeeCalculator.amountFor(FEE, MonthTreatment.PRORATED, 0, 31))
                .isEqualByComparingTo("0.00");
    }

    @Test
    void treatmentResolveReplacesOnlyDefault() {
        assertThat(MonthTreatment.DEFAULT.resolve(MonthTreatment.PRORATED)).isEqualTo(MonthTreatment.PRORATED);
        assertThat(MonthTreatment.FULL.resolve(MonthTreatment.PRORATED)).isEqualTo(MonthTreatment.FULL);
        assertThat(MonthTreatment.EXEMPT.resolve(MonthTreatment.FULL)).isEqualTo(MonthTreatment.EXEMPT);
    }

    @Test
    void rejectsUnresolvedTreatmentInvalidFeeAndInvalidDays() {
        assertThatThrownBy(() -> MonthlyFeeCalculator.amountFor(FEE, MonthTreatment.DEFAULT, 31, 31))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> MonthlyFeeCalculator.amountFor(BigDecimal.ZERO, MonthTreatment.FULL, 31, 31))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> MonthlyFeeCalculator.amountFor(FEE, MonthTreatment.PRORATED, 32, 31))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> MonthlyFeeCalculator.amountFor(FEE, MonthTreatment.PRORATED, 5, 27))
                .isInstanceOf(InvalidChargeDataException.class);
    }
}
