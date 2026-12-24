package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Email;

public interface SessionTerminatorPort {

    /**
     * Encerra todas as sessões abertas da conta (em qualquer aparelho).
     */
    void terminateAllOf(Email email);
}
