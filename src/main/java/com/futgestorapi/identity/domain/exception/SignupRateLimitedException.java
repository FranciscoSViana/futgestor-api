package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class SignupRateLimitedException extends BusinessRuleException {

    public SignupRateLimitedException() {
        super("SIGNUP_RATE_LIMITED", "Muitas tentativas de cadastro. Aguarde um pouco e tente de novo.");
    }
}
