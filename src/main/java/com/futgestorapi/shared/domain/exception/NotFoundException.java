package com.futgestorapi.shared.domain.exception;

/**
 * Recurso inexistente (ou inacessível para o grupo da requisição).
 */
public abstract class NotFoundException extends DomainException {

    protected NotFoundException(String code, String message) {
        super(code, message);
    }
}
