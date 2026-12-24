package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.ChangeMemberRoleCommand;
import com.futgestorapi.identity.application.port.out.GroupManagersPort;
import com.futgestorapi.identity.application.port.out.LoadMembershipPort;
import com.futgestorapi.identity.application.port.out.SaveMembershipPort;
import com.futgestorapi.identity.application.result.MemberRoleResult;
import com.futgestorapi.identity.domain.exception.LastManagerException;
import com.futgestorapi.identity.domain.exception.MemberWithoutAccountException;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberAccountLookup;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ChangeMemberRoleServiceTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID memberId = UUID.randomUUID();
    private final UserId user = UserId.newId();
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final MemberAccountLookup accounts = mock(MemberAccountLookup.class);
    private final LoadMembershipPort load = mock(LoadMembershipPort.class);
    private final SaveMembershipPort save = mock(SaveMembershipPort.class);
    private final GroupManagersPort managers = mock(GroupManagersPort.class);
    private final ChangeMemberRoleService service =
            new ChangeMemberRoleService(managerAccess, accounts, load, save, managers);

    private void givenAccountWithRole(GroupRole role, boolean active) {
        when(accounts.findLinkedUserId(group, memberId)).thenReturn(Optional.of(user.value()));
        when(load.find(user, group)).thenReturn(Optional.of(new GroupMembership(user, group, role, active)));
        when(save.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private ChangeMemberRoleCommand command(GroupRole role) {
        return new ChangeMemberRoleCommand(group, MANAGER, memberId, role);
    }

    @Test
    void promotesAMemberToManager() {
        givenAccountWithRole(GroupRole.MEMBER, true);

        MemberRoleResult result = service.execute(command(GroupRole.MANAGER));

        assertThat(result.role()).isEqualTo(GroupRole.MANAGER);
        verify(managerAccess).requireManager(MANAGER, group);
        verify(save).save(new GroupMembership(user, group, GroupRole.MANAGER, true));
        verifyNoInteractions(managers);
    }

    @Test
    void demotesAManagerWhenAnotherOneRemains() {
        givenAccountWithRole(GroupRole.MANAGER, true);
        when(managers.lockAndCountActiveManagers(group)).thenReturn(2);

        MemberRoleResult result = service.execute(command(GroupRole.MEMBER));

        assertThat(result.role()).isEqualTo(GroupRole.MEMBER);
        verify(save).save(new GroupMembership(user, group, GroupRole.MEMBER, true));
    }

    @Test
    void refusesToDemoteTheLastManager() {
        givenAccountWithRole(GroupRole.MANAGER, true);
        when(managers.lockAndCountActiveManagers(group)).thenReturn(1);

        assertThatThrownBy(() -> service.execute(command(GroupRole.MEMBER)))
                .isInstanceOf(LastManagerException.class);
        verify(save, never()).save(any());
    }

    @Test
    void repeatingTheCurrentRoleChangesNothing() {
        givenAccountWithRole(GroupRole.MANAGER, true);

        MemberRoleResult result = service.execute(command(GroupRole.MANAGER));

        assertThat(result.role()).isEqualTo(GroupRole.MANAGER);
        verify(save, never()).save(any());
        verifyNoInteractions(managers);
    }

    @Test
    void aMemberWithoutAccountCannotHaveARole() {
        when(accounts.findLinkedUserId(group, memberId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(command(GroupRole.MANAGER)))
                .isInstanceOf(MemberWithoutAccountException.class);
        verify(save, never()).save(any());
    }

    @Test
    void anInactiveMembershipCountsAsWithoutAccount() {
        givenAccountWithRole(GroupRole.MEMBER, false);

        assertThatThrownBy(() -> service.execute(command(GroupRole.MANAGER)))
                .isInstanceOf(MemberWithoutAccountException.class);
        verify(save, never()).save(any());
    }

    @Test
    void aNonManagerNeverReachesTheAccount() {
        doThrow(new SecurityException("não é gestor")).when(managerAccess).requireManager(MANAGER, group);

        assertThatThrownBy(() -> service.execute(command(GroupRole.MANAGER)))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(accounts, load, save, managers);
    }
}
