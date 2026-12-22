package com.futgestorapi.event.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventSplitTest {

    private static EventParticipant person(String weight) {
        return new EventParticipant(UUID.randomUUID(), weight == null ? null : new BigDecimal(weight));
    }

    private static BigDecimal sum(List<EventShare> shares) {
        return shares.stream().map(EventShare::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void equalWeightsSplitEvenly() {
        List<EventShare> shares = EventSplit.split(new BigDecimal("600.00"), List.of(person(null), person(null), person(null)));

        assertThat(shares).extracting(EventShare::amount)
                .allSatisfy(amount -> assertThat(amount).isEqualByComparingTo("200.00"));
    }

    @Test
    void theLeftoverCentGoesToTheFirstInATie() {
        List<EventShare> shares = EventSplit.split(new BigDecimal("100.00"), List.of(person(null), person(null), person(null)));

        assertThat(shares).extracting(EventShare::amount)
                .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .containsExactly(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33"));
        assertThat(sum(shares)).isEqualByComparingTo("100.00");
    }

    @Test
    void weightsChangeTheShares() {
        List<EventShare> shares = EventSplit.split(new BigDecimal("90.00"), List.of(person("2"), person("1")));

        assertThat(shares.get(0).amount()).isEqualByComparingTo("60.00");
        assertThat(shares.get(1).amount()).isEqualByComparingTo("30.00");
    }

    @Test
    void zeroWeightIsExemptAndGetsNoShare() {
        EventParticipant exempt = person("0");
        EventParticipant payer = person("1");

        List<EventShare> shares = EventSplit.split(new BigDecimal("80.00"), List.of(exempt, payer));

        assertThat(shares).hasSize(1);
        assertThat(shares.get(0).memberId()).isEqualTo(payer.memberId());
        assertThat(shares.get(0).amount()).isEqualByComparingTo("80.00");
    }

    @Test
    void theSharesAlwaysAddUpToTheTotal() {
        BigDecimal[] costs = {new BigDecimal("0.01"), new BigDecimal("1234.56"), new BigDecimal("999.99")};
        List<EventParticipant> people = List.of(person("1"), person("1.5"), person("0.33"), person("2.75"), person("1"));

        for (BigDecimal cost : costs) {
            assertThat(sum(EventSplit.split(cost, people))).isEqualByComparingTo(cost);
        }
    }

    @Test
    void aShareOfZeroCentsGeneratesNothing() {
        EventParticipant first = person("1");
        List<EventShare> shares = EventSplit.split(new BigDecimal("0.01"), List.of(first, person("1")));

        assertThat(shares).hasSize(1);
        assertThat(shares.get(0).memberId()).isEqualTo(first.memberId());
        assertThat(shares.get(0).amount()).isEqualByComparingTo("0.01");
    }

    @Test
    void noCostOrNoPayingParticipantIsABusinessRuleError() {
        assertThatThrownBy(() -> EventSplit.split(BigDecimal.ZERO, List.of(person(null))))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_COST_REQUIRED"));
        assertThatThrownBy(() -> EventSplit.split(BigDecimal.TEN, List.of()))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_NO_PAYING_PARTICIPANTS"));
        assertThatThrownBy(() -> EventSplit.split(BigDecimal.TEN, List.of(person("0"))))
                .isInstanceOf(BusinessRuleException.class);
    }
}
