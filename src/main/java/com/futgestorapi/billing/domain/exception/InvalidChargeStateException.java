package com.futgestorapi.billing.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class InvalidChargeStateException extends BusinessRuleException {

    public InvalidChargeStateException(String message) {
        super("INVALID_CHARGE_STATE", message);
    }
}
