package com.futgestorapi.event.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventTest {

    private final GroupId group = new GroupId(UUID.randomUUID());

    private Event valid() {
        return Event.create(group, EventType.BARBECUE, "  Churrasco  ", LocalDate.of(2027, 1, 23), "  ", null,
                new BigDecimal("600"));
    }

    @Test
    void createNormalizesTextAndMoney() {
        Event event = valid();

        assertThat(event.title()).isEqualTo("Churrasco");
        assertThat(event.location()).isNull();
        assertThat(event.totalCost()).isEqualByComparingTo("600.00");
        assertThat(event.totalCost().scale()).isEqualTo(2);
        assertThat(event.participants()).isEmpty();
    }

    @Test
    void invalidDataIsABusinessRuleError() {
        assertThatThrownBy(() -> Event.create(group, EventType.OTHER, " ", LocalDate.of(2027, 1, 1), null, null,
                BigDecimal.ONE))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_INVALID"));
        assertThatThrownBy(() -> Event.create(group, EventType.OTHER, "Jogo", LocalDate.of(2027, 1, 1), null, null,
                new BigDecimal("-1")))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> Event.create(group, EventType.OTHER, "Jogo", null, null, null, BigDecimal.ONE))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void duplicatedParticipantIsRejected() {
        UUID member = UUID.randomUUID();

        assertThatThrownBy(() -> valid().withParticipants(List.of(
                new EventParticipant(member, null), new EventParticipant(member, BigDecimal.TEN))))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_PARTICIPANT_DUPLICATED"));
    }

    @Test
    void withParticipantsKeepsTheDetailsAndWithDetailsKeepsTheParticipants() {
        UUID member = UUID.randomUUID();
        Event withPeople = valid().withParticipants(List.of(new EventParticipant(member, new BigDecimal("2"))));

        Event renamed = withPeople.withDetails(EventType.SOCIAL, "Confra", LocalDate.of(2027, 2, 1), "Bar", "x",
                new BigDecimal("90.50"));

        assertThat(renamed.id()).isEqualTo(withPeople.id());
        assertThat(renamed.type()).isEqualTo(EventType.SOCIAL);
        assertThat(renamed.participants()).hasSize(1);
        assertThat(renamed.participants().get(0).weight()).isEqualByComparingTo("2.00");
    }
}
