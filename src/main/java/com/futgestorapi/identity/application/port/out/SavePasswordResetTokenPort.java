package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.PasswordResetToken;
import com.futgestorapi.identity.domain.model.UserId;

import java.time.Instant;

public interface SavePasswordResetTokenPort {

    PasswordResetToken save(PasswordResetToken token);

    /**
     * Gasta todo link ainda aberto da conta: um pedido novo substitui os anteriores.
     */
    void invalidatePendingOf(UserId userId, Instant now);
}
