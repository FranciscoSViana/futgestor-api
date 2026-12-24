package com.futgestorapi.event.application.result;

import com.futgestorapi.event.domain.model.EventType;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Visão de um evento para qualquer membro do grupo: sem custo e sem a lista de nomes dos participantes.
 */
public record EventAgendaItemResult(
        UUID id, EventType type, String title, LocalDate date, String location, String notes,
        int participantCount, boolean participating) {
}
