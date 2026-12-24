package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Email;

public interface SignupThrottlePort {

    /**
     * Conta um pedido vindo deste IP (já em hash). Falso quando o limite da janela foi atingido.
     */
    boolean tryAcquireIp(String ipHash);

    /**
     * Conta um pedido para este e-mail. Falso quando o limite da janela foi atingido.
     */
    boolean tryAcquireEmail(Email email);
}
