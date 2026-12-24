package com.futgestorapi.identity.application.command;

import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;
import java.util.UUID;

public record ChangeMemberRoleCommand(GroupId groupId, String requesterEmail, UUID memberId, GroupRole role) {

    public ChangeMemberRoleCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requesterEmail, "requesterEmail");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(role, "role");
    }
}
