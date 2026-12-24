package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Email;

public interface RecoveryThrottlePort {

    /**
     * Registra um pedido de recuperação para o e-mail. Falso quando ele passou do limite da janela.
     */
    boolean tryAcquire(Email email);
}
