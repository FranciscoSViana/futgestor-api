package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

/**
 * {@code chargeDifference}: quando verdadeiro, cobranças já pagas que ficaram abaixo do novo valor geram uma
 * cobrança de ajuste. {@code adjustmentDueDate} é opcional; vazio usa o vencimento da cobrança original.
 */
public record RegenerateMonthChargesCommand(
        GroupId groupId, YearMonth month, boolean chargeDifference, LocalDate adjustmentDueDate, String requestedBy) {

    public RegenerateMonthChargesCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(month, "month");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
