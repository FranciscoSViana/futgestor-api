package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.ConflictException;

public class EmailAlreadyRegisteredException extends ConflictException {

    public EmailAlreadyRegisteredException() {
        super("EMAIL_ALREADY_REGISTERED",
                "Este e-mail já possui conta. Entre com sua senha para aceitar o convite.");
    }
}
