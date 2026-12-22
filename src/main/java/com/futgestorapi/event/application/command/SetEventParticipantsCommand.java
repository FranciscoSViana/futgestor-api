package com.futgestorapi.event.application.command;

import com.futgestorapi.event.domain.model.EventParticipant;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Substitui a lista inteira de participantes do evento.
 */
public record SetEventParticipantsCommand(
        GroupId groupId, UUID eventId, List<EventParticipant> participants, String requestedBy) {

    public SetEventParticipantsCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(participants, "participants");
        Objects.requireNonNull(requestedBy, "requestedBy");
        participants = List.copyOf(participants);
    }
}
