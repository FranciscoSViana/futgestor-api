package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserId;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserIdLookupServiceTest {

    private final LoadUserPort loadUserPort = mock(LoadUserPort.class);
    private final UserIdLookupService service = new UserIdLookupService(loadUserPort);

    @Test
    void findsTheUserIdFromTheSessionUsername() {
        UserAccount account = UserAccount.invite(UserId.newId(), new Email("ana@it.test"), "Ana").activate("hash");
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.of(account));

        assertThat(service.findUserId("ana@it.test")).contains(account.id().value());
    }

    @Test
    void unknownUsernameHasNoId() {
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.empty());

        assertThat(service.findUserId("ninguem@it.test")).isEmpty();
    }
}
