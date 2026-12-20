package com.futgestorapi.member.adapter.in.web.mapper;

import com.futgestorapi.member.adapter.in.web.dto.request.ChangeMemberStatusRequest;
import com.futgestorapi.member.adapter.in.web.dto.request.RegisterMemberRequest;
import com.futgestorapi.member.adapter.in.web.dto.request.UpdateMemberRequest;
import com.futgestorapi.member.adapter.in.web.dto.response.MemberResponse;
import com.futgestorapi.member.application.command.ChangeMemberStatusCommand;
import com.futgestorapi.member.application.command.RegisterMemberCommand;
import com.futgestorapi.member.application.command.UpdateMemberCommand;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;

public final class MemberWebMapper {

    private MemberWebMapper() {
    }

    public static RegisterMemberCommand toCommand(RegisterMemberRequest request, GroupId groupId, String requestedBy) {
        return new RegisterMemberCommand(groupId, request.fullName(), request.phone(), request.position(),
                request.joinedOn(), request.notes(), requestedBy);
    }

    public static UpdateMemberCommand toCommand(
            UpdateMemberRequest request, GroupId groupId, MemberId memberId, String requestedBy) {
        return new UpdateMemberCommand(groupId, memberId, request.fullName(), request.phone(), request.position(),
                request.joinedOn(), request.notes(), requestedBy);
    }

    public static ChangeMemberStatusCommand toCommand(
            ChangeMemberStatusRequest request, GroupId groupId, MemberId memberId, String requestedBy) {
        return new ChangeMemberStatusCommand(groupId, memberId, request.action(), requestedBy);
    }

    public static MemberResponse toResponse(MemberResult result) {
        return new MemberResponse(
                result.id().value(),
                result.fullName(),
                result.phone(),
                result.position(),
                result.joinedOn(),
                result.notes(),
                result.status(),
                result.hasLogin());
    }
}
