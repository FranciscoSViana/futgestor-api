package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class InvitationExpiredException extends BusinessRuleException {

    public InvitationExpiredException() {
        super("INVITATION_EXPIRED", "Convite expirado. Peça um novo ao gestor do grupo.");
    }
}
