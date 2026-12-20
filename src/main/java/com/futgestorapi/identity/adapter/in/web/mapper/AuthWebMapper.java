package com.futgestorapi.identity.adapter.in.web.mapper;

import com.futgestorapi.identity.adapter.in.web.dto.response.MeResponse;
import com.futgestorapi.identity.adapter.in.web.dto.response.MembershipResponse;
import com.futgestorapi.identity.application.result.CurrentUserResult;

public final class AuthWebMapper {

    private AuthWebMapper() {
    }

    public static MeResponse toResponse(CurrentUserResult result) {
        return new MeResponse(
                result.userId().value(),
                result.email().value(),
                result.fullName(),
                result.memberships().stream()
                        .map(membership -> new MembershipResponse(
                                membership.groupId().value(), membership.role().name()))
                        .toList());
    }
}
