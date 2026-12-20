package com.futgestorapi.shared.domain.exception;

import java.util.Objects;

/**
 * Base de todas as exceções de negócio. A mensagem é sempre segura para o usuário final (pt-BR),
 * e o código é estável para o front-end tratar (ex.: GROUP_NOT_FOUND).
 */
public abstract class DomainException extends RuntimeException {

    private final String code;

    protected DomainException(String code, String message) {
        super(message);
        this.code = Objects.requireNonNull(code, "code must not be null");
    }

    public String code() {
        return code;
    }
}
