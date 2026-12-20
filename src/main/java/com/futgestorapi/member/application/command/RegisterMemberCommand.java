package com.futgestorapi.member.application.command;

import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;

public record RegisterMemberCommand(
        GroupId groupId,
        String fullName,
        String phone,
        MemberPosition position,
        LocalDate joinedOn,
        String notes,
        String requestedBy) {

    @Override
    public String toString() {
        return "RegisterMemberCommand[groupId=" + groupId + ", position=" + position + "]";
    }
}
