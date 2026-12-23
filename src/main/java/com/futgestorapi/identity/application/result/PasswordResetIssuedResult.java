package com.futgestorapi.identity.application.result;

import com.futgestorapi.identity.domain.model.RecoveryChannel;

import java.time.Instant;

/**
 * {@code token} só vem preenchido no canal MANUAL (o gestor repassa o link). Nos demais canais o link
 * vai direto à pessoa e nem o gestor o vê.
 */
public record PasswordResetIssuedResult(RecoveryChannel channel, boolean delivered, String token, Instant expiresAt) {

    @Override
    public String toString() {
        return "PasswordResetIssuedResult[channel=" + channel + ", delivered=" + delivered
                + ", token=***, expiresAt=" + expiresAt + "]";
    }
}
