package com.futgestorapi.shared.domain.exception;

/**
 * A pessoa está autenticada, mas não pode realizar a operação.
 */
public abstract class ForbiddenException extends DomainException {

    protected ForbiddenException(String code, String message) {
        super(code, message);
    }
}
