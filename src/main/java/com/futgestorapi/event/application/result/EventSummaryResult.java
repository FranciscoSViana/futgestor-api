package com.futgestorapi.event.application.result;

import com.futgestorapi.event.domain.model.EventType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record EventSummaryResult(
        UUID id, EventType type, String title, LocalDate date, BigDecimal totalCost, int participantCount) {
}
