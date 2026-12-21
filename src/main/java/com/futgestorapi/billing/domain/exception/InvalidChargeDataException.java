package com.futgestorapi.billing.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class InvalidChargeDataException extends BusinessRuleException {

    public InvalidChargeDataException(String message) {
        super("INVALID_CHARGE_DATA", message);
    }
}
