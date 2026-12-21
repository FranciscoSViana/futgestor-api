package com.futgestorapi.billing.application.command;

import com.futgestorapi.billing.domain.model.OpeningBalanceType;
import com.futgestorapi.shared.domain.model.GroupId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * {@code cutoffDate} é o primeiro dia de um mês (data de corte do grupo, ex.: 2027-01-01).
 */
public record SetOpeningBalanceCommand(
        GroupId groupId, UUID memberId, OpeningBalanceType type, BigDecimal amount, LocalDate cutoffDate,
        String note, String requestedBy) {

    public SetOpeningBalanceCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(cutoffDate, "cutoffDate");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
