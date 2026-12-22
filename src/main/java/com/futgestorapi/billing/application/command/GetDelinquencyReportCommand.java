package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;
import java.util.Objects;

/**
 * {@code asOf} é opcional: sem ele vale a data de hoje (fuso de São Paulo).
 */
public record GetDelinquencyReportCommand(GroupId groupId, LocalDate asOf, String requestedBy) {

    public GetDelinquencyReportCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
