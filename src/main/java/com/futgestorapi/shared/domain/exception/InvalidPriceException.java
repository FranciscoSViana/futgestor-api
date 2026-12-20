package com.futgestorapi.shared.domain.exception;

public class InvalidPriceException extends BusinessRuleException {

    public InvalidPriceException(String message) {
        super("INVALID_PRICE", message);
    }
}
