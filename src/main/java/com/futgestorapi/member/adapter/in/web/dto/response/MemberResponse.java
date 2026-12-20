package com.futgestorapi.member.adapter.in.web.dto.response;

import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.MemberStatus;

import java.time.LocalDate;
import java.util.UUID;

public record MemberResponse(
        UUID id,
        String fullName,
        String phone,
        MemberPosition position,
        LocalDate joinedOn,
        String notes,
        MemberStatus status,
        boolean hasLogin) {

    @Override
    public String toString() {
        return "MemberResponse[id=" + id + ", status=" + status + "]";
    }
}
