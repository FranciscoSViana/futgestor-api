package com.futgestorapi.event.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record EventSummaryResponse(
        UUID id, String type, String title, LocalDate date, BigDecimal totalCost, int participantCount) {
}
