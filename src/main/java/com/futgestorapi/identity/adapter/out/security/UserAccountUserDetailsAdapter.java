package com.futgestorapi.identity.adapter.out.security;

import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.application.port.out.LoginThrottlePort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserStatus;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

/**
 * Ensina o Spring Security a buscar a conta. Não há papéis globais: a autorização é por grupo.
 * Todo motivo de falha vira a mesma mensagem, para não revelar quais e-mails existem.
 */
@Component
class UserAccountUserDetailsAdapter implements UserDetailsService {

    private static final String GENERIC_FAILURE = "Credenciais inválidas.";

    private final LoadUserPort loadUserPort;
    private final LoginThrottlePort loginThrottlePort;

    UserAccountUserDetailsAdapter(LoadUserPort loadUserPort, LoginThrottlePort loginThrottlePort) {
        this.loadUserPort = loadUserPort;
        this.loginThrottlePort = loginThrottlePort;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        Email email;
        try {
            email = new Email(username);
        } catch (RuntimeException invalidEmail) {
            throw new UsernameNotFoundException(GENERIC_FAILURE);
        }

        UserAccount account = loadUserPort.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(GENERIC_FAILURE));
        if (account.passwordHash() == null) {
            throw new UsernameNotFoundException(GENERIC_FAILURE);
        }

        return User.withUsername(account.email().value())
                .password(account.passwordHash())
                .authorities(AuthorityUtils.NO_AUTHORITIES)
                .disabled(account.status() != UserStatus.ACTIVE)
                .accountLocked(loginThrottlePort.isLocked(email))
                .build();
    }
}
