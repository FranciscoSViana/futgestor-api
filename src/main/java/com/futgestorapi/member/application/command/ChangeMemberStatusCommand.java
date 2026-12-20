package com.futgestorapi.member.application.command;

import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.member.domain.model.MemberStatusAction;
import com.futgestorapi.shared.domain.model.GroupId;

public record ChangeMemberStatusCommand(
        GroupId groupId, MemberId memberId, MemberStatusAction action, String requestedBy) {
}
