package com.futgestorapi.shared.domain.exception;

/**
 * Recurso inexistente (ou inacessível para o grupo da requisição).
 */
public class NotFoundException extends DomainException {

    public NotFoundException(String code, String message) {
        super(code, message);
    }
}
