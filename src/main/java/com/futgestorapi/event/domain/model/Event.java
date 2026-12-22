package com.futgestorapi.event.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Evento do grupo (churrasco, jogo, confraternização). O custo total e os pesos dos participantes alimentam
 * o rateio.
 */
public record Event(
        EventId id,
        GroupId groupId,
        EventType type,
        String title,
        LocalDate date,
        String location,
        String notes,
        BigDecimal totalCost,
        List<EventParticipant> participants) {

    public static final int MAX_TITLE = 80;
    public static final int MAX_LOCATION = 120;
    public static final int MAX_NOTES = 500;
    public static final int MAX_PARTICIPANTS = 200;

    public Event {
        if (id == null || groupId == null || type == null || date == null) {
            throw new BusinessRuleException("EVENT_INVALID", "O evento exige id, grupo, tipo e data");
        }
        title = title == null ? "" : title.strip();
        if (title.length() < 2 || title.length() > MAX_TITLE) {
            throw new BusinessRuleException("EVENT_INVALID", "O título deve ter de 2 a " + MAX_TITLE + " caracteres");
        }
        location = blankToNull(location);
        if (location != null && location.length() > MAX_LOCATION) {
            throw new BusinessRuleException("EVENT_INVALID", "O local excede " + MAX_LOCATION + " caracteres");
        }
        notes = blankToNull(notes);
        if (notes != null && notes.length() > MAX_NOTES) {
            throw new BusinessRuleException("EVENT_INVALID", "A observação excede " + MAX_NOTES + " caracteres");
        }
        if (totalCost == null || totalCost.signum() < 0) {
            throw new BusinessRuleException("EVENT_INVALID", "O custo total não pode ser negativo");
        }
        totalCost = totalCost.setScale(2, RoundingMode.HALF_UP);
        participants = participants == null ? List.of() : List.copyOf(participants);
        if (participants.size() > MAX_PARTICIPANTS) {
            throw new BusinessRuleException("EVENT_INVALID", "O evento aceita no máximo " + MAX_PARTICIPANTS + " participantes");
        }
        Set<UUID> seen = new HashSet<>();
        for (EventParticipant participant : participants) {
            if (!seen.add(participant.memberId())) {
                throw new BusinessRuleException("EVENT_PARTICIPANT_DUPLICATED", "Há participante repetido na lista");
            }
        }
    }

    public static Event create(
            GroupId groupId, EventType type, String title, LocalDate date, String location, String notes,
            BigDecimal totalCost) {
        return new Event(EventId.newId(), groupId, type, title, date, location, notes, totalCost, List.of());
    }

    public Event withDetails(
            EventType newType, String newTitle, LocalDate newDate, String newLocation, String newNotes,
            BigDecimal newTotalCost) {
        return new Event(id, groupId, newType, newTitle, newDate, newLocation, newNotes, newTotalCost, participants);
    }

    public Event withParticipants(List<EventParticipant> newParticipants) {
        return new Event(id, groupId, type, title, date, location, notes, totalCost, newParticipants);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
