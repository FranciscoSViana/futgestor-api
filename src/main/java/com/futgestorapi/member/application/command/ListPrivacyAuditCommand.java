package com.futgestorapi.member.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

public record ListPrivacyAuditCommand(GroupId groupId, String requestedBy) {

    public ListPrivacyAuditCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
