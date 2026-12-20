package com.futgestorapi.shared.domain.exception;

/**
 * Conflito com o estado atual, como duplicidade ou versão desatualizada.
 */
public abstract class ConflictException extends DomainException {

    protected ConflictException(String code, String message) {
        super(code, message);
    }
}
