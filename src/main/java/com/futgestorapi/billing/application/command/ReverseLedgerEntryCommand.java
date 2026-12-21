package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * {@code occurredOn} é opcional: sem ele vale a data de hoje.
 */
public record ReverseLedgerEntryCommand(
        GroupId groupId, UUID entryId, LocalDate occurredOn, String note, String requestedBy) {

    public ReverseLedgerEntryCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(entryId, "entryId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
