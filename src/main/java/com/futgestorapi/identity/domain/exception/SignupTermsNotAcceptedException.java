package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class SignupTermsNotAcceptedException extends BusinessRuleException {

    public SignupTermsNotAcceptedException() {
        super("SIGNUP_TERMS_NOT_ACCEPTED", "Para criar a conta, aceite os Termos de Uso e a Política de Privacidade.");
    }
}
