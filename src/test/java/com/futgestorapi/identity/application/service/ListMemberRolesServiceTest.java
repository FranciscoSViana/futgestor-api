package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.ListMemberRolesCommand;
import com.futgestorapi.identity.application.port.out.LoadGroupMembershipsPort;
import com.futgestorapi.identity.application.result.MemberRoleResult;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.LinkedAccountsLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ListMemberRolesServiceTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LinkedAccountsLookup linked = mock(LinkedAccountsLookup.class);
    private final LoadGroupMembershipsPort memberships = mock(LoadGroupMembershipsPort.class);
    private final ListMemberRolesService service = new ListMemberRolesService(managerAccess, linked, memberships);

    @Test
    void joinsEachLinkedMemberWithTheRoleOfItsActiveAccount() {
        UserId ana = UserId.newId();
        UserId bruno = UserId.newId();
        UserId carla = UserId.newId();
        UUID anaMember = UUID.randomUUID();
        UUID brunoMember = UUID.randomUUID();
        UUID carlaMember = UUID.randomUUID();
        when(linked.findLinkedUserIdsByMember(group)).thenReturn(Map.of(
                anaMember, ana.value(), brunoMember, bruno.value(), carlaMember, carla.value()));
        // Carla tem conta mas o vínculo com este grupo está inativo: não aparece.
        when(memberships.findActiveByGroup(group)).thenReturn(List.of(
                new GroupMembership(ana, group, GroupRole.MANAGER, true),
                new GroupMembership(bruno, group, GroupRole.MEMBER, true)));

        List<MemberRoleResult> result = service.execute(new ListMemberRolesCommand(group, MANAGER));

        assertThat(result).containsExactlyInAnyOrder(
                new MemberRoleResult(anaMember, GroupRole.MANAGER),
                new MemberRoleResult(brunoMember, GroupRole.MEMBER));
        verify(managerAccess).requireManager(MANAGER, group);
    }

    @Test
    void aNonManagerSeesNothing() {
        doThrow(new SecurityException("não é gestor")).when(managerAccess).requireManager(MANAGER, group);

        assertThatThrownBy(() -> service.execute(new ListMemberRolesCommand(group, MANAGER)))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(linked, memberships);
    }
}
