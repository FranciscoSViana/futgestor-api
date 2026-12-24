package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class LastManagerException extends BusinessRuleException {

    public LastManagerException() {
        super("LAST_MANAGER",
                "O grupo precisa ter ao menos um gestor. Promova outra pessoa a gestor antes de rebaixar este.");
    }
}
