package com.futgestorapi.member.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class AnonymizeConfirmationMismatchException extends BusinessRuleException {

    public AnonymizeConfirmationMismatchException() {
        super("ANONYMIZE_CONFIRMATION_MISMATCH",
                "O nome digitado não confere com o do membro. Nada foi alterado.");
    }
}
