package com.futgestorapi.shared.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyTest {

    @Test
    void alwaysHasTwoDecimalPlaces() {
        assertThat(Money.of("70").toString()).isEqualTo("70.00");
        assertThat(Money.of(new BigDecimal("1410.5")).toString()).isEqualTo("1410.50");
    }

    @Test
    void roundsHalfUp() {
        assertThat(Money.of("10.005").toString()).isEqualTo("10.01");
        assertThat(Money.of("10.004").toString()).isEqualTo("10.00");
    }

    @Test
    void sameValueIsEqualRegardlessOfTheInputScale() {
        assertThat(Money.of("70")).isEqualTo(Money.of("70.00"));
    }

    @Test
    void reproducesTheGroupsMonthlyResult() {
        Money rent = Money.of("1410.00");
        Money fee = Money.of("70.00");

        assertThat(fee.times(23).subtract(rent)).isEqualTo(Money.of("200.00"));
        assertThat(fee.times(19).subtract(rent)).isEqualTo(Money.of("-80.00"));
        assertThat(fee.times(19).subtract(rent).isNegative()).isTrue();
    }

    @Test
    void addComparisonAndSignChecks() {
        assertThat(Money.of("10").add(Money.of("0.50"))).isEqualTo(Money.of("10.50"));
        assertThat(Money.of("70").compareTo(Money.of("80"))).isNegative();
        assertThat(Money.ZERO.isZero()).isTrue();
        assertThat(Money.of("0.01").isPositive()).isTrue();
    }
}
