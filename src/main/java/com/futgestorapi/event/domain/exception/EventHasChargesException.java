package com.futgestorapi.event.domain.exception;

import com.futgestorapi.shared.domain.exception.ConflictException;

/**
 * Evento que já gerou cobranças (mesmo canceladas) fica no histórico: o ledger é imutável.
 */
public class EventHasChargesException extends ConflictException {

    public EventHasChargesException() {
        super("EVENT_HAS_CHARGES",
                "Este evento já gerou cobranças e não pode ser excluído. Cancele as cobranças dele no mês, se for o caso.");
    }
}
