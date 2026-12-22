package com.futgestorapi.event.application.result;

import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.shared.domain.model.MemberName;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Evento com os nomes dos participantes, em ordem alfabética.
 */
public record EventResult(
        UUID id,
        EventType type,
        String title,
        LocalDate date,
        String location,
        String notes,
        BigDecimal totalCost,
        List<EventParticipantResult> participants) {

    private static final String UNKNOWN_MEMBER = "(membro não encontrado)";

    public EventResult {
        participants = List.copyOf(participants);
    }

    public static EventResult from(Event event, List<MemberName> directory) {
        Map<UUID, String> names = directory.stream()
                .collect(Collectors.toMap(MemberName::memberId, MemberName::fullName, (first, second) -> first));
        List<EventParticipantResult> participants = event.participants().stream()
                .map(participant -> new EventParticipantResult(
                        participant.memberId(),
                        names.getOrDefault(participant.memberId(), UNKNOWN_MEMBER),
                        participant.weight()))
                .sorted(Comparator.comparing(EventParticipantResult::memberName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        return new EventResult(
                event.id().value(), event.type(), event.title(), event.date(), event.location(), event.notes(),
                event.totalCost(), participants);
    }
}
