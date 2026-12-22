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

    /**
     * Resposta completa (gestor).
     */
    public static MemberResponse toResponse(MemberResult result) {
        return toResponse(result, true, true);
    }

    /**
     * Resposta com os dados privados sob controle: telefone e observações só saem quando permitido.
     */
    public static MemberResponse toResponse(MemberResult result, boolean withPhone, boolean withNotes) { // NOVO
        return new MemberResponse(
                result.id().value(),
                result.fullName(),
                withPhone ? result.phone() : null,
                result.position(),
                result.joinedOn(),
                withNotes ? result.notes() : null,
                result.status(),
                result.hasLogin());
    }
}
