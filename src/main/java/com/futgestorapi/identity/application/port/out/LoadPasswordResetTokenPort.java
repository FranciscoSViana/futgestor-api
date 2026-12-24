package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.PasswordResetToken;

import java.util.Optional;

public interface LoadPasswordResetTokenPort {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
}
