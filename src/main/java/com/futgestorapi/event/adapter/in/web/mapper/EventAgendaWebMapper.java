package com.futgestorapi.event.adapter.in.web.mapper;

import com.futgestorapi.event.adapter.in.web.dto.response.EventAgendaItemResponse;
import com.futgestorapi.event.application.result.EventAgendaItemResult;

public final class EventAgendaWebMapper {

    private EventAgendaWebMapper() {
    }

    public static EventAgendaItemResponse toResponse(EventAgendaItemResult result) {
        return new EventAgendaItemResponse(
                result.id(), result.type().name(), result.title(), result.date(), result.location(), result.notes(),
                result.participantCount(), result.participating());
    }
}
