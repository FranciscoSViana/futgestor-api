package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.LoadUserMembershipsPort;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.application.result.CurrentUserResult;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetCurrentUserServiceTest {

    private final LoadUserPort loadUserPort = mock(LoadUserPort.class);
    private final LoadUserMembershipsPort membershipsPort = mock(LoadUserMembershipsPort.class);
    private final GetCurrentUserService service = new GetCurrentUserService(loadUserPort, membershipsPort);

    @Test
    void returnsTheUserWithHisActiveMemberships() {
        UserAccount account = UserAccount.invite(UserId.newId(), new Email("ana@it.test"), "Ana").activate("hash");
        GroupMembership membership =
                new GroupMembership(account.id(), new GroupId(UUID.randomUUID()), GroupRole.MANAGER, true);
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.of(account));
        when(membershipsPort.findActiveByUser(account.id())).thenReturn(List.of(membership));

        CurrentUserResult result = service.execute(new Email("ana@it.test"));

        assertThat(result.fullName()).isEqualTo("Ana");
        assertThat(result.memberships()).containsExactly(membership);
    }

    @Test
    void sessionPointingToAMissingAccountIsAnInconsistencyNotASilentSuccess() {
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new Email("sumiu@it.test")))
                .isInstanceOf(IllegalStateException.class);
    }
}
