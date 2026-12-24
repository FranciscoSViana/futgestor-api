package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class SignupLinkInvalidException extends BusinessRuleException {

    public SignupLinkInvalidException() {
        super("SIGNUP_LINK_INVALID", "Link inválido, expirado ou já utilizado. Faça o cadastro novamente.");
    }
}
