package com.futgestorapi.event.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record EventSplitResponse(
        UUID eventId, String title, LocalDate date, BigDecimal totalCost, List<EventShareResponse> shares) {
}
