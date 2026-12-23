package com.futgestorapi.identity.adapter.in.web.mapper;

import com.futgestorapi.identity.adapter.in.web.dto.response.MeResponse;
import com.futgestorapi.identity.application.result.CurrentUserResult;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.GroupSummary;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuthWebMapperTest {

    private static final GroupId TQFC = new GroupId(UUID.randomUUID());
    private static final GroupId OLD = new GroupId(UUID.randomUUID());

    private CurrentUserResult result(GroupMembership... memberships) {
        return new CurrentUserResult(UserId.newId(), new Email("ana@it.test"), "Ana", List.of(memberships));
    }

    @Test
    void addsSlugAndNameOfEachActiveGroup() {
        UserId user = UserId.newId();
        CurrentUserResult result = new CurrentUserResult(user, new Email("ana@it.test"), "Ana",
                List.of(new GroupMembership(user, TQFC, GroupRole.MANAGER, true)));

        MeResponse response = AuthWebMapper.toResponse(result,
                Map.of(TQFC, new GroupSummary(TQFC, "tqfc", "TQFC")));

        assertThat(response.memberships()).hasSize(1);
        assertThat(response.memberships().get(0).groupId()).isEqualTo(TQFC.value());
        assertThat(response.memberships().get(0).groupSlug()).isEqualTo("tqfc");
        assertThat(response.memberships().get(0).groupName()).isEqualTo("TQFC");
        assertThat(response.memberships().get(0).role()).isEqualTo("MANAGER");
    }

    @Test
    void keepsTheMembershipWithoutSlugWhenTheGroupIsNotActive() {
        UserId user = UserId.newId();
        CurrentUserResult result = new CurrentUserResult(user, new Email("ana@it.test"), "Ana",
                List.of(new GroupMembership(user, OLD, GroupRole.MEMBER, true)));

        MeResponse response = AuthWebMapper.toResponse(result, Map.of());

        assertThat(response.memberships()).hasSize(1);
        assertThat(response.memberships().get(0).groupSlug()).isNull();
        assertThat(response.memberships().get(0).groupName()).isNull();
    }
}