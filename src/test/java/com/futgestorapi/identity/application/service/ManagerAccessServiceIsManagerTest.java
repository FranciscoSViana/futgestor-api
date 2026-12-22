package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.LoadMembershipPort;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ManagerAccessServiceIsManagerTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final String USERNAME = "gestor@it.test";

    private final LoadUserPort loadUserPort = mock(LoadUserPort.class);
    private final LoadMembershipPort loadMembershipPort = mock(LoadMembershipPort.class);
    private final ManagerAccessService service = new ManagerAccessService(loadUserPort, loadMembershipPort);
    private final UserAccount user =
            UserAccount.invite(UserId.newId(), new Email(USERNAME), "Gestor").activate("$2a$hash");

    private void givenMembership(GroupRole role, boolean active) {
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.of(user));
        when(loadMembershipPort.find(any(), any()))
                .thenReturn(Optional.of(new GroupMembership(user.id(), GROUP, role, active)));
    }

    @Test
    void activeManagerIsAManager() {
        givenMembership(GroupRole.MANAGER, true);

        assertThat(service.isManager(USERNAME, GROUP)).isTrue();
    }

    @Test
    void ordinaryOrInactiveMembersAreNot() {
        givenMembership(GroupRole.MEMBER, true);
        assertThat(service.isManager(USERNAME, GROUP)).isFalse();

        givenMembership(GroupRole.MANAGER, false);
        assertThat(service.isManager(USERNAME, GROUP)).isFalse();
    }

    @Test
    void unknownUserIsNotAManager() {
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.empty());

        assertThat(service.isManager(USERNAME, GROUP)).isFalse();
    }
}
