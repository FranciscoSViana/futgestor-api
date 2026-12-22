package com.futgestorapi.billing.domain.exception;

import com.futgestorapi.shared.domain.exception.ConflictException;

public class EventChargesAlreadyIssuedException extends ConflictException {

    public EventChargesAlreadyIssuedException() {
        super("EVENT_ALREADY_BILLED",
                "As cobranças deste evento já foram geradas. Cancele-as para gerar de novo.");
    }
}
