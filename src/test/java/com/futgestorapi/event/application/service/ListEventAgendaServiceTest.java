package com.futgestorapi.event.application.service;

import com.futgestorapi.event.application.command.ListEventAgendaCommand;
import com.futgestorapi.event.application.port.out.ListEventsPort;
import com.futgestorapi.event.application.result.EventAgendaItemResult;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventParticipant;
import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.MyMemberLookup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListEventAgendaServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-10T15:00:00Z"), ZoneOffset.UTC);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID me = UUID.randomUUID();
    private final ListEventsPort events = mock(ListEventsPort.class);
    private final MyMemberLookup lookup = mock(MyMemberLookup.class);
    private final ListEventAgendaService service = new ListEventAgendaService(events, lookup, CLOCK);

    private Event event(String title, String date, List<EventParticipant> participants) {
        return Event.create(group, EventType.BARBECUE, title, LocalDate.parse(date), "Sede", null, new BigDecimal("300"))
                .withParticipants(participants);
    }

    @Test
    void showsOnlyTodayOnwardsClosestFirstAndMarksMyParticipation() {
        when(lookup.findMemberId(any(), any())).thenReturn(Optional.of(me));
        when(events.findByGroup(group)).thenReturn(List.of(
                event("Longe", "2027-03-01", List.of()),
                event("Hoje", "2027-01-10", List.of(new EventParticipant(me, BigDecimal.ONE),
                        new EventParticipant(UUID.randomUUID(), BigDecimal.ONE))),
                event("Passado", "2027-01-09", List.of()),
                event("Perto", "2027-02-01", List.of(new EventParticipant(UUID.randomUUID(), BigDecimal.ONE)))));

        List<EventAgendaItemResult> result = service.execute(new ListEventAgendaCommand(group, "ana@web.test"));

        assertThat(result).extracting(EventAgendaItemResult::title).containsExactly("Hoje", "Perto", "Longe");
        assertThat(result).extracting(EventAgendaItemResult::participating).containsExactly(true, false, false);
        assertThat(result.get(0).participantCount()).isEqualTo(2);
    }

    @Test
    void anAccountNotLinkedToAMemberIsNeverMarkedAsParticipating() {
        when(lookup.findMemberId(any(), any())).thenReturn(Optional.empty());
        when(events.findByGroup(group)).thenReturn(List.of(
                event("Hoje", "2027-01-10", List.of(new EventParticipant(me, BigDecimal.ONE)))));

        List<EventAgendaItemResult> result = service.execute(new ListEventAgendaCommand(group, "gestor@web.test"));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).participating()).isFalse();
    }
}
