package com.futgestorapi.identity.adapter.in.web.dto.response;

import java.time.Instant;

/**
 * {@code token} só aparece no canal MANUAL, uma vez. Nos outros canais o link foi direto à pessoa.
 */
public record PasswordResetIssuedResponse(String channel, boolean delivered, String token, Instant expiresAt) {

    @Override
    public String toString() {
        return "PasswordResetIssuedResponse[channel=" + channel + ", delivered=" + delivered
                + ", token=***, expiresAt=" + expiresAt + "]";
    }
}
