package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;
import java.util.UUID;

public record GetMemberStatementCommand(GroupId groupId, UUID memberId, String requestedBy) {

    public GetMemberStatementCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
