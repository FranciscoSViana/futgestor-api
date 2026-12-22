package com.futgestorapi.identity.adapter.in.web.mapper;

import com.futgestorapi.identity.adapter.in.web.dto.request.AcceptInvitationRequest;
import com.futgestorapi.identity.adapter.in.web.dto.request.InviteUserRequest;
import com.futgestorapi.identity.adapter.in.web.dto.response.InvitationIssuedResponse;
import com.futgestorapi.identity.application.command.AcceptInvitationCommand;
import com.futgestorapi.identity.application.command.InviteUserCommand;
import com.futgestorapi.identity.application.result.InvitationIssuedResult;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;

public final class InvitationWebMapper {

    private InvitationWebMapper() {
    }

    public static AcceptInvitationCommand toCommand(AcceptInvitationRequest request) {
        return new AcceptInvitationCommand(request.token().trim(), request.password());
    }

    public static InviteUserCommand toCommand(InviteUserRequest request, GroupId groupId, UserId invitedBy) {
        return new InviteUserCommand(
                groupId,
                invitedBy,
                new Email(request.email().trim()),
                request.fullName().trim(),
                GroupRole.valueOf(request.role()),
                request.memberId()); // NOVO
    }

    public static InvitationIssuedResponse toResponse(InvitationIssuedResult result) {
        return new InvitationIssuedResponse(result.invitationId().value(), result.token(), result.expiresAt());
    }
}
