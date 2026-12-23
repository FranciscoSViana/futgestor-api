package com.futgestorapi.identity.application.port.in;

public interface PurgeExpiredPasswordResetTokensUseCase {

    /**
     * Devolve quantos links vencidos foram apagados.
     */
    int execute();
}
