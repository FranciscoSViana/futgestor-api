package com.futgestorapi.identity.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

public record ListMemberRolesCommand(GroupId groupId, String requesterEmail) {

    public ListMemberRolesCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requesterEmail, "requesterEmail");
    }
}
