package com.futgestorapi.event.application.command;

import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.shared.domain.model.GroupId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public record UpdateEventCommand(
        GroupId groupId, UUID eventId, EventType type, String title, LocalDate date, String location, String notes,
        BigDecimal totalCost, String requestedBy) {

    public UpdateEventCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(totalCost, "totalCost");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
