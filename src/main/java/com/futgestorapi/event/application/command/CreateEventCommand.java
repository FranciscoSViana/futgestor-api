package com.futgestorapi.event.application.command;

import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.shared.domain.model.GroupId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public record CreateEventCommand(
        GroupId groupId, EventType type, String title, LocalDate date, String location, String notes,
        BigDecimal totalCost, String requestedBy) {

    public CreateEventCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(totalCost, "totalCost");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
