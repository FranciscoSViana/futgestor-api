package com.futgestorapi.identity.application.command;

import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

public record InviteUserCommand(GroupId groupId, UserId invitedBy, Email email, String fullName, GroupRole role) {

    public InviteUserCommand {
        Objects.requireNonNull(groupId, "groupId must not be null");
        Objects.requireNonNull(invitedBy, "invitedBy must not be null");
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(fullName, "fullName must not be null");
        Objects.requireNonNull(role, "role must not be null");
    }
}
