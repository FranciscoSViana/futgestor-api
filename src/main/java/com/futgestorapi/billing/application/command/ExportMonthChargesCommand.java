package com.futgestorapi.billing.application.command;

import com.futgestorapi.billing.domain.model.ExportFormat;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.Objects;

public record ExportMonthChargesCommand(GroupId groupId, YearMonth month, ExportFormat format, String requestedBy) {

    public ExportMonthChargesCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(month, "month");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
