package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class PasswordResetLinkInvalidException extends BusinessRuleException {

    public PasswordResetLinkInvalidException() {
        super("PASSWORD_RESET_LINK_INVALID", "Link inválido, expirado ou já utilizado. Peça um novo.");
    }
}
