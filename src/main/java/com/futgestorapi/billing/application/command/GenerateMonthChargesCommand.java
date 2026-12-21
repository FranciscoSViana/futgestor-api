package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.Objects;

public record GenerateMonthChargesCommand(GroupId groupId, YearMonth month, String requestedBy) {

    public GenerateMonthChargesCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(month, "month");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
