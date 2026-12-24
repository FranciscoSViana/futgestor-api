package com.futgestorapi.member.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class PhoneRequiredForConsentException extends BusinessRuleException {

    public PhoneRequiredForConsentException() {
        super("PHONE_REQUIRED_FOR_CONSENT", "Cadastre o telefone do membro antes de autorizar a cobrança pelo WhatsApp.");
    }
}
