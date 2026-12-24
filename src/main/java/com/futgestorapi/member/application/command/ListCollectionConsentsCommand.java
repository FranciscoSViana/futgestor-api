package com.futgestorapi.member.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

public record ListCollectionConsentsCommand(GroupId groupId, String requestedBy) {

    public ListCollectionConsentsCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
