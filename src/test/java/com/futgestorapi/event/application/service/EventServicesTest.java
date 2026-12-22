package com.futgestorapi.event.application.service;

import com.futgestorapi.event.application.command.*;
import com.futgestorapi.event.application.port.out.ListEventsPort;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.application.port.out.SaveEventPort;
import com.futgestorapi.event.application.result.EventResult;
import com.futgestorapi.event.application.result.EventSummaryResult;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventParticipant;
import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EventServicesTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final SaveEventPort save = mock(SaveEventPort.class);
    private final LoadEventPort load = mock(LoadEventPort.class);
    private final ListEventsPort list = mock(ListEventsPort.class);
    private final MemberDirectoryLookup directory = mock(MemberDirectoryLookup.class);

    private final CreateEventService create = new CreateEventService(managerAccess, save);
    private final UpdateEventService update = new UpdateEventService(managerAccess, load, save, directory);
    private final SetEventParticipantsService setParticipants =
            new SetEventParticipantsService(managerAccess, load, save, directory);
    private final GetEventService get = new GetEventService(managerAccess, load, directory);
    private final ListEventsService listService = new ListEventsService(managerAccess, list);

    private Event existing() {
        return Event.create(group, EventType.BARBECUE, "Churrasco", LocalDate.of(2027, 1, 23), "Sede", null,
                new BigDecimal("600"));
    }

    private void givenSaveReturnsWhatItReceives() {
        when(save.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void givenDirectory() {
        when(directory.findAllOf(group)).thenReturn(List.of(new MemberName(ana, "Ana Souza"), new MemberName(bruno, "Bruno Lima")));
    }

    @Test
    void createSavesTheEventAfterCheckingTheManager() {
        givenSaveReturnsWhatItReceives();

        EventResult result = create.execute(new CreateEventCommand(group, EventType.MATCH, " Racha ",
                LocalDate.of(2027, 2, 6), null, null, BigDecimal.ZERO, MANAGER));

        assertThat(result.title()).isEqualTo("Racha");
        assertThat(result.type()).isEqualTo(EventType.MATCH);
        assertThat(result.participants()).isEmpty();
        verify(managerAccess).requireManager(MANAGER, group);
    }

    @Test
    void updateChangesTheDetailsAndKeepsTheParticipants() {
        Event current = existing().withParticipants(List.of(new EventParticipant(ana, null)));
        when(load.findByIdAndGroup(any(), any())).thenReturn(Optional.of(current));
        givenSaveReturnsWhatItReceives();
        givenDirectory();

        EventResult result = update.execute(new UpdateEventCommand(group, current.id().value(), EventType.SOCIAL,
                "Confra", LocalDate.of(2027, 3, 1), "Bar", "x", new BigDecimal("90"), MANAGER));

        assertThat(result.title()).isEqualTo("Confra");
        assertThat(result.participants()).extracting("memberName").containsExactly("Ana Souza");
    }

    @Test
    void updateOfAnUnknownEventIsNotFound() {
        when(load.findByIdAndGroup(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> update.execute(new UpdateEventCommand(group, UUID.randomUUID(), EventType.OTHER,
                "Jogo", LocalDate.of(2027, 3, 1), null, null, BigDecimal.ONE, MANAGER)))
                .isInstanceOf(NotFoundException.class);
        verify(save, never()).save(any());
    }

    @Test
    void participantsAreReplacedAndListedByName() {
        Event current = existing();
        when(load.findByIdAndGroup(any(), any())).thenReturn(Optional.of(current));
        givenSaveReturnsWhatItReceives();
        givenDirectory();

        EventResult result = setParticipants.execute(new SetEventParticipantsCommand(group, current.id().value(),
                List.of(new EventParticipant(bruno, null), new EventParticipant(ana, new BigDecimal("2"))), MANAGER));

        assertThat(result.participants()).extracting("memberName").containsExactly("Ana Souza", "Bruno Lima");
        assertThat(result.participants().get(0).weight()).isEqualByComparingTo("2.00");
        assertThat(result.participants().get(1).weight()).isEqualByComparingTo("1.00");
    }

    @Test
    void aMemberOutsideTheGroupIsRejectedAndNothingIsSaved() {
        Event current = existing();
        when(load.findByIdAndGroup(any(), any())).thenReturn(Optional.of(current));
        givenDirectory();

        assertThatThrownBy(() -> setParticipants.execute(new SetEventParticipantsCommand(group,
                current.id().value(), List.of(new EventParticipant(UUID.randomUUID(), null)), MANAGER)))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_MEMBER_NOT_FOUND"));
        verify(save, never()).save(any());
    }

    @Test
    void getReturnsTheEventAndAnUnknownOneIsNotFound() {
        Event current = existing();
        when(load.findByIdAndGroup(any(), any())).thenReturn(Optional.of(current)).thenReturn(Optional.empty());
        givenDirectory();

        assertThat(get.execute(new GetEventCommand(group, current.id().value(), MANAGER)).title())
                .isEqualTo("Churrasco");
        assertThatThrownBy(() -> get.execute(new GetEventCommand(group, UUID.randomUUID(), MANAGER)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void listSummarizesWithTheParticipantCount() {
        Event event = existing().withParticipants(List.of(new EventParticipant(ana, null), new EventParticipant(bruno, null)));
        when(list.findByGroup(group)).thenReturn(List.of(event));

        List<EventSummaryResult> result = listService.execute(new ListEventsCommand(group, MANAGER));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).participantCount()).isEqualTo(2);
        assertThat(result.get(0).totalCost()).isEqualByComparingTo("600.00");
    }

    @Test
    void nonManagerIsBlockedBeforeAnythingIsReadOrSaved() {
        doThrow(new IllegalStateException("sem acesso")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> create.execute(new CreateEventCommand(group, EventType.OTHER, "Jogo",
                LocalDate.of(2027, 1, 1), null, null, BigDecimal.ZERO, "intruso")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> listService.execute(new ListEventsCommand(group, "intruso")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(save, load, list, directory);
    }
}
