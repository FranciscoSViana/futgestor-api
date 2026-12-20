package com.futgestorapi.shared.domain.exception;

/**
 * Violação de regra de negócio: o pedido é válido, mas a regra não permite.
 */
public abstract class BusinessRuleException extends DomainException {

    protected BusinessRuleException(String code, String message) {
        super(code, message);
    }
}
