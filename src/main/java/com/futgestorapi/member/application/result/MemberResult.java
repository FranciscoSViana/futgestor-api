package com.futgestorapi.member.application.result;

import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;

public record MemberResult(
        MemberId id,
        GroupId groupId,
        String fullName,
        String phone,
        MemberPosition position,
        LocalDate joinedOn,
        String notes,
        MemberStatus status,
        boolean hasLogin) {

    public static MemberResult from(Member member) {
        return new MemberResult(
                member.id(),
                member.groupId(),
                member.fullName(),
                member.phone() == null ? null : member.phone().digits(),
                member.position(),
                member.joinedOn(),
                member.notes(),
                member.status(),
                member.hasLogin());
    }

    @Override
    public String toString() {
        return "MemberResult[id=" + id + ", status=" + status + "]";
    }
}
