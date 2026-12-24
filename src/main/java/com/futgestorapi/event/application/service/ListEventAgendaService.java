package com.futgestorapi.event.application.service;

import com.futgestorapi.event.application.command.ListEventAgendaCommand;
import com.futgestorapi.event.application.port.in.ListEventAgendaUseCase;
import com.futgestorapi.event.application.port.out.ListEventsPort;
import com.futgestorapi.event.application.result.EventAgendaItemResult;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventParticipant;
import com.futgestorapi.shared.tenant.MyMemberLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Agenda de eventos para todo membro do grupo. O acesso ao grupo já foi conferido pelo filtro de tenant; aqui só
 * se descobre se a pessoa da sessão está na lista de cada evento.
 */
@Service
@Transactional(readOnly = true)
public class ListEventAgendaService implements ListEventAgendaUseCase {

    private final ListEventsPort listEventsPort;
    private final MyMemberLookup myMemberLookup;
    private final Clock clock;

    public ListEventAgendaService(ListEventsPort listEventsPort, MyMemberLookup myMemberLookup, Clock clock) {
        this.listEventsPort = listEventsPort;
        this.myMemberLookup = myMemberLookup;
        this.clock = clock;
    }

    @Override
    public List<EventAgendaItemResult> execute(ListEventAgendaCommand command) {
        LocalDate today = LocalDate.now(clock);
        Optional<UUID> me = myMemberLookup.findMemberId(command.groupId(), command.requestedBy());
        return listEventsPort.findByGroup(command.groupId()).stream()
                .filter(event -> !event.date().isBefore(today))
                .sorted(Comparator.comparing(Event::date))
                .map(event -> new EventAgendaItemResult(
                        event.id().value(), event.type(), event.title(), event.date(), event.location(),
                        event.notes(), event.participants().size(), isIn(event, me)))
                .toList();
    }

    private static boolean isIn(Event event, Optional<UUID> me) {
        return me.isPresent() && event.participants().stream()
                .map(EventParticipant::memberId)
                .anyMatch(me.get()::equals);
    }
}
