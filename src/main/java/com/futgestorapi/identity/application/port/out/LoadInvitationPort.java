package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Invitation;

import java.util.Optional;

public interface LoadInvitationPort {

    Optional<Invitation> findByTokenHash(String tokenHash);
}
