package com.futgestorapi.member.application.command;

import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

public record SetCollectionConsentCommand(GroupId groupId, MemberId memberId, boolean whatsapp, String requestedBy) {

    public SetCollectionConsentCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
