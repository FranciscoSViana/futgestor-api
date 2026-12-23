package com.futgestorapi.identity.adapter.in.web.mapper;

import com.futgestorapi.identity.adapter.in.web.dto.response.MeResponse;
import com.futgestorapi.identity.adapter.in.web.dto.response.MembershipResponse;
import com.futgestorapi.identity.application.result.CurrentUserResult;
import com.futgestorapi.shared.domain.model.GroupId; // NOVO
import com.futgestorapi.shared.tenant.GroupSummary; // NOVO

import java.util.Map; // NOVO

public final class AuthWebMapper {

    private AuthWebMapper() {
    }

    public static MeResponse toResponse(CurrentUserResult result, Map<GroupId, GroupSummary> groups) { // NOVO
        return new MeResponse(
                result.userId().value(),
                result.email().value(),
                result.fullName(),
                result.memberships().stream()
                        .map(membership -> { // NOVO
                            GroupSummary group = groups.get(membership.groupId()); // NOVO
                            return new MembershipResponse( // NOVO
                                    membership.groupId().value(),
                                    group == null ? null : group.slug(), // NOVO
                                    group == null ? null : group.name(), // NOVO
                                    membership.role().name());
                        }) // NOVO
                        .toList());
    }
}