package com.futgestorapi.event.adapter.in.web.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Substitui a lista inteira de participantes. Lista vazia remove todos.
 */
public record SetEventParticipantsRequest(
        @NotNull @Size(max = 200) List<@Valid EventParticipantRequest> participants) {
}
