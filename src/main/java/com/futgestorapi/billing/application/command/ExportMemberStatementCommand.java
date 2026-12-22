package com.futgestorapi.billing.application.command;

import com.futgestorapi.billing.domain.model.ExportFormat;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;
import java.util.UUID;

public record ExportMemberStatementCommand(GroupId groupId, UUID memberId, ExportFormat format, String requestedBy) {

    public ExportMemberStatementCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
