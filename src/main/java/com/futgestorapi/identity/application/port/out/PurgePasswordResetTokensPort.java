package com.futgestorapi.identity.application.port.out;

import java.time.Instant;

public interface PurgePasswordResetTokensPort {

    /**
     * Apaga os links que expiraram antes de {@code cutoff} (usados ou não) e devolve quantos foram.
     */
    int deleteExpiredBefore(Instant cutoff);
}
