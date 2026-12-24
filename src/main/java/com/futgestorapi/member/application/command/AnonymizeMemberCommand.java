package com.futgestorapi.member.application.command;

import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

/**
 * {@code confirmName} é o nome do membro digitado pelo gestor: a anonimização não tem volta e só vale se conferir.
 */
public record AnonymizeMemberCommand(GroupId groupId, MemberId memberId, String confirmName, String requestedBy) {

    public AnonymizeMemberCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
