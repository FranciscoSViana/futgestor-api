package com.futgestorapi.member.application.command;

import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

public record ExportMemberDataCommand(GroupId groupId, MemberId memberId, String requestedBy) {

    public ExportMemberDataCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
