package com.futgestorapi.identity.adapter.out.security;

import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.application.port.out.LoginThrottlePort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserId;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserAccountUserDetailsAdapterTest {

    private final LoadUserPort loadUserPort = mock(LoadUserPort.class);
    private final LoginThrottlePort loginThrottlePort = mock(LoginThrottlePort.class);
    private final UserAccountUserDetailsAdapter adapter = new UserAccountUserDetailsAdapter(loadUserPort, loginThrottlePort);

    @Test
    void activeAccountBecomesAnEnabledUserWithItsPasswordHashAndNoGlobalAuthorities() {
        UserAccount account = UserAccount.invite(UserId.newId(), new Email("ana@it.test"), "Ana").activate("$2a$hash");
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.of(account));

        UserDetails details = adapter.loadUserByUsername("ana@it.test");

        assertThat(details.getUsername()).isEqualTo("ana@it.test");
        assertThat(details.getPassword()).isEqualTo("$2a$hash");
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.getAuthorities()).isEmpty();
    }

    @Test
    void accountThatNeverSetAPasswordCannotAuthenticate() {
        UserAccount pending = UserAccount.invite(UserId.newId(), new Email("pendente@it.test"), "Pendente");
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> adapter.loadUserByUsername("pendente@it.test"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void unknownEmailFailsWithTheSameGenericMessage() {
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adapter.loadUserByUsername("ninguem@it.test"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Credenciais inválidas.");
    }

    @Test
    void malformedUsernameFailsWithTheSameGenericMessage() {
        assertThatThrownBy(() -> adapter.loadUserByUsername("isto-nao-e-email"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Credenciais inválidas.");
    }

    @Test
    void throttledEmailIsReportedAsLocked() {
        UserAccount account = UserAccount.invite(UserId.newId(), new Email("ana@it.test"), "Ana").activate("$2a$hash");
        when(loadUserPort.findByEmail(any())).thenReturn(Optional.of(account));
        when(loginThrottlePort.isLocked(any())).thenReturn(true);

        assertThat(adapter.loadUserByUsername("ana@it.test").isAccountNonLocked()).isFalse();
    }
}
