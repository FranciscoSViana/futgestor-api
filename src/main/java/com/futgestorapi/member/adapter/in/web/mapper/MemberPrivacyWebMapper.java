package com.futgestorapi.member.adapter.in.web.mapper;

import com.futgestorapi.member.adapter.in.web.dto.request.AnonymizeMemberRequest;
import com.futgestorapi.member.adapter.in.web.dto.response.AnonymizeMemberResponse;
import com.futgestorapi.member.adapter.in.web.dto.response.MemberPersonalDataResponse;
import com.futgestorapi.member.adapter.in.web.dto.response.PrivacyAuditEntryResponse;
import com.futgestorapi.member.application.command.AnonymizeMemberCommand;
import com.futgestorapi.member.application.result.AnonymizeMemberResult;
import com.futgestorapi.member.application.result.MemberPersonalDataResult;
import com.futgestorapi.member.application.result.PrivacyAuditEntryResult;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.UUID;

public final class MemberPrivacyWebMapper {

    private MemberPrivacyWebMapper() {
    }

    public static AnonymizeMemberCommand toCommand(
            AnonymizeMemberRequest request, GroupId groupId, UUID memberId, String requestedBy) {
        return new AnonymizeMemberCommand(groupId, new MemberId(memberId), request.confirmName(), requestedBy);
    }

    public static MemberPersonalDataResponse toResponse(MemberPersonalDataResult result) {
        return new MemberPersonalDataResponse(
                result.memberId(), result.fullName(), result.phone(), result.position(), result.joinedOn(),
                result.notes(), result.status(), result.anonymized(), result.whatsappCollectionConsent(),
                result.consentUpdatedAt(), result.accountEmail(),
                result.invitations().stream()
                        .map(invitation -> new MemberPersonalDataResponse.InvitationDataResponse(
                                invitation.email(), invitation.status(), invitation.createdAt(),
                                invitation.acceptedAt()))
                        .toList(),
                result.exportedAt());
    }

    public static AnonymizeMemberResponse toResponse(AnonymizeMemberResult result) {
        return new AnonymizeMemberResponse(result.memberId(), result.anonymizedAt());
    }

    public static PrivacyAuditEntryResponse toResponse(PrivacyAuditEntryResult result) {
        return new PrivacyAuditEntryResponse(
                result.id(), result.memberId(), result.memberName(), result.action(), result.performedBy(),
                result.performedAt());
    }
}
