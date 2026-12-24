package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Email;

import java.time.Instant;

/**
 * Os três e-mails do cadastro. Cada um tem o seu modelo (template) no repositório, em resources/mail.
 */
public interface SignupMailPort {

    void sendConfirmation(Email to, String fullName, String link, Instant expiresAt);

    void sendWelcome(Email to, String fullName, String groupName, String loginLink);

    void sendAlreadyRegistered(Email to, String fullName, String loginLink);
}
