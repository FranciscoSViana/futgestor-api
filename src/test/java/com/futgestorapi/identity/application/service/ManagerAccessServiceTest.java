package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.LoadMembershipPort;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.domain.exception.NotGroupManagerException;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ManagerAccessServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final String USERNAME = "gestor@it.test";

    private final LoadUserPort loadUserPort = mock(LoadUserPort.class);
    private final LoadMembershipPort loadMembershipPort = mock(LoadMembershipPort.class);
    private final ManagerAccessService service = new ManagerAccessService(loadUserPort, loadMembershipPort);
    private final UserAccount user =
            UserAccount.invite(UserId.newId(), new Email(USERNAME), "Gestor").activate("$2a$hash");

    private void givenUserWithMembership(GroupRole role, boolean active) {
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.of(user));
        when(loadMembershipPort.find(any(), any()))
                .thenReturn(Optional.of(new GroupMembership(user.id(), GROUP, role, active)));
    }

    @Test
    void activeManagerPasses() {
        givenUserWithMembership(GroupRole.MANAGER, true);

        assertThatCode(() -> service.requireManager(USERNAME, GROUP)).doesNotThrowAnyException();
    }

    @Test
    void ordinaryMemberIsDenied() {
        givenUserWithMembership(GroupRole.MEMBER, true);

        assertThatThrownBy(() -> service.requireManager(USERNAME, GROUP)).isInstanceOf(NotGroupManagerException.class);
    }

    @Test
    void inactiveManagerIsDenied() {
        givenUserWithMembership(GroupRole.MANAGER, false);

        assertThatThrownBy(() -> service.requireManager(USERNAME, GROUP)).isInstanceOf(NotGroupManagerException.class);
    }

    @Test
    void unknownUserIsDenied() {
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireManager(USERNAME, GROUP)).isInstanceOf(NotGroupManagerException.class);
    }

    @Test
    void personWithoutMembershipInTheGroupIsDenied() {
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.of(user));
        when(loadMembershipPort.find(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireManager(USERNAME, GROUP)).isInstanceOf(NotGroupManagerException.class);
    }
}
