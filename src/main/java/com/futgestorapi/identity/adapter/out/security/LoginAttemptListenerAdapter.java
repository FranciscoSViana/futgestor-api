package com.futgestorapi.identity.adapter.out.security;

import com.futgestorapi.identity.application.port.out.LoginThrottlePort;
import com.futgestorapi.identity.domain.model.Email;

import java.util.Optional;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/**
 * Só senha errada conta como falha. Tentar durante o bloqueio não prolonga o bloqueio.
 */
@Component
class LoginAttemptListenerAdapter {

    private final LoginThrottlePort loginThrottlePort;

    LoginAttemptListenerAdapter(LoginThrottlePort loginThrottlePort) {
        this.loginThrottlePort = loginThrottlePort;
    }

    @EventListener
    void onBadCredentials(AuthenticationFailureBadCredentialsEvent event) {
        emailOf(event.getAuthentication().getName()).ifPresent(loginThrottlePort::recordFailure);
    }

    @EventListener
    void onSuccess(AuthenticationSuccessEvent event) {
        emailOf(event.getAuthentication().getName()).ifPresent(loginThrottlePort::reset);
    }

    private static Optional<Email> emailOf(String username) {
        try {
            return Optional.of(new Email(username));
        } catch (RuntimeException malformed) {
            return Optional.empty();
        }
    }
}
