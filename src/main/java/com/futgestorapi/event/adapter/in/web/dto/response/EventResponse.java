package com.futgestorapi.event.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record EventResponse(
        UUID id,
        String type,
        String title,
        LocalDate date,
        String location,
        String notes,
        BigDecimal totalCost,
        List<EventParticipantResponse> participants) {
}
