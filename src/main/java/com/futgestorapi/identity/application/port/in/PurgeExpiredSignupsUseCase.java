package com.futgestorapi.identity.application.port.in;

public interface PurgeExpiredSignupsUseCase {

    /**
     * Devolve quantos pedidos de cadastro vencidos foram apagados.
     */
    int execute();
}
