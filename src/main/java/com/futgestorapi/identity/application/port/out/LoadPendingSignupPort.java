package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.PendingSignup;

import java.util.Optional;

public interface LoadPendingSignupPort {

    Optional<PendingSignup> findByTokenHash(String tokenHash);
}
