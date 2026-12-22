package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;
import java.util.Objects;

/**
 * {@code from}, {@code to} e {@code action} são opcionais: sem datas valem os últimos 30 dias.
 */
public record GetAuditTrailCommand(GroupId groupId, LocalDate from, LocalDate to, String action, String requestedBy) {

    public GetAuditTrailCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
