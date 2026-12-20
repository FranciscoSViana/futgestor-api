package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class WeakPasswordException extends BusinessRuleException {

    public WeakPasswordException() {
        super("WEAK_PASSWORD", "A senha deve ter entre 10 e 72 caracteres.");
    }
}
