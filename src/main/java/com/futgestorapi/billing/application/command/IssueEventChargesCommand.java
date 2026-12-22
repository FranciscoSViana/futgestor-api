package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Pedido para cobrar o rateio de um evento. O billing não conhece o evento: recebe só o identificador, a
 * descrição, a data e a parte de cada membro.
 */
public record IssueEventChargesCommand(
        GroupId groupId, UUID eventId, String description, LocalDate eventDate,
        List<EventChargeShareCommand> shares, String requestedBy) {

    public IssueEventChargesCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(eventDate, "eventDate");
        Objects.requireNonNull(shares, "shares");
        Objects.requireNonNull(requestedBy, "requestedBy");
        shares = List.copyOf(shares);
    }
}
