package com.futgestorapi.event.adapter.in.web.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record EventAgendaItemResponse(
        UUID id, String type, String title, LocalDate date, String location, String notes,
        int participantCount, boolean participating) {
}
