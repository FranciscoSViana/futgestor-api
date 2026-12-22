package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.Objects;

public record GetCollectionReportCommand(GroupId groupId, YearMonth from, YearMonth to, String requestedBy) {

    public GetCollectionReportCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
