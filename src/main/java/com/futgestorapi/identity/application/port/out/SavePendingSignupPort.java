package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.PendingSignup;

public interface SavePendingSignupPort {

    PendingSignup save(PendingSignup signup);

    /**
     * Apaga os pedidos ainda não confirmados deste e-mail: um novo pedido substitui o anterior.
     */
    void deleteUnconfirmedOf(Email email);
}
