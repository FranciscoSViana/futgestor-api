package com.futgestorapi.event.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventParticipantTest {

    @Test
    void missingWeightDefaultsToOne() {
        EventParticipant participant = new EventParticipant(UUID.randomUUID(), null);

        assertThat(participant.weight()).isEqualByComparingTo("1.00");
        assertThat(participant.weight().scale()).isEqualTo(2);
    }

    @Test
    void zeroMeansExemptAndTenIsTheLimit() {
        assertThat(new EventParticipant(UUID.randomUUID(), BigDecimal.ZERO).weight().signum()).isZero();
        assertThat(new EventParticipant(UUID.randomUUID(), BigDecimal.TEN).weight()).isEqualByComparingTo("10.00");
    }

    @Test
    void negativeOrTooBigWeightIsRejected() {
        assertThatThrownBy(() -> new EventParticipant(UUID.randomUUID(), new BigDecimal("-0.01")))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_WEIGHT_INVALID"));
        assertThatThrownBy(() -> new EventParticipant(UUID.randomUUID(), new BigDecimal("10.01")))
                .isInstanceOf(BusinessRuleException.class);
    }
}
