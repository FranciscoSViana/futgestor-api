package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.LoadMembershipPort;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ActiveGroupLookup;
import com.futgestorapi.shared.tenant.TenantAccess;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GroupAccessServiceTest {

    private final ActiveGroupLookup groups = mock(ActiveGroupLookup.class);
    private final LoadUserPort users = mock(LoadUserPort.class);
    private final LoadMembershipPort memberships = mock(LoadMembershipPort.class);
    private final GroupAccessService service = new GroupAccessService(groups, users, memberships);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UserAccount user =
            UserAccount.invite(UserId.newId(), new Email("ana@it.test"), "Ana").activate("hash");

    @Test
    void unknownOrInactiveGroupIsNotFound() {
        when(groups.findActiveGroupId("fantasma")).thenReturn(Optional.empty());

        assertThat(service.resolve("ana@it.test", "fantasma")).isEqualTo(TenantAccess.groupNotFound());
    }

    @Test
    void activeMemberIsGrantedTheGroup() {
        when(groups.findActiveGroupId("tqfc")).thenReturn(Optional.of(group));
        when(users.findByEmail(any())).thenReturn(Optional.of(user));
        when(memberships.find(user.id(), group))
                .thenReturn(Optional.of(new GroupMembership(user.id(), group, GroupRole.MEMBER, true)));

        assertThat(service.resolve("ana@it.test", "tqfc")).isEqualTo(TenantAccess.granted(group));
    }

    @Test
    void personWithoutAnyMembershipInThatGroupIsNotAMember() {
        when(groups.findActiveGroupId("tqfc")).thenReturn(Optional.of(group));
        when(users.findByEmail(any())).thenReturn(Optional.of(user));
        when(memberships.find(user.id(), group)).thenReturn(Optional.empty());

        assertThat(service.resolve("ana@it.test", "tqfc")).isEqualTo(TenantAccess.notAMember());
    }

    @Test
    void deactivatedMembershipIsNotAMember() {
        when(groups.findActiveGroupId("tqfc")).thenReturn(Optional.of(group));
        when(users.findByEmail(any())).thenReturn(Optional.of(user));
        when(memberships.find(user.id(), group))
                .thenReturn(Optional.of(new GroupMembership(user.id(), group, GroupRole.MANAGER, false)));

        assertThat(service.resolve("ana@it.test", "tqfc")).isEqualTo(TenantAccess.notAMember());
    }
}
