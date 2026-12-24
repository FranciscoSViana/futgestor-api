package com.futgestorapi.identity.adapter.in.web.mapper;

import com.futgestorapi.identity.adapter.in.web.dto.request.ChangeMemberRoleRequest;
import com.futgestorapi.identity.adapter.in.web.dto.response.MemberRoleResponse;
import com.futgestorapi.identity.application.command.ChangeMemberRoleCommand;
import com.futgestorapi.identity.application.result.MemberRoleResult;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.UUID;

public final class MemberRoleWebMapper {

    private MemberRoleWebMapper() {
    }

    public static ChangeMemberRoleCommand toCommand(
            ChangeMemberRoleRequest request, GroupId groupId, String requesterEmail, UUID memberId) {
        return new ChangeMemberRoleCommand(groupId, requesterEmail, memberId, GroupRole.valueOf(request.role()));
    }

    public static MemberRoleResponse toResponse(MemberRoleResult result) {
        return new MemberRoleResponse(result.memberId(), result.role().name());
    }
}
