package com.futgestorapi.plan.domain.exception;

import com.futgestorapi.shared.domain.exception.NotFoundException;

public class FeeExemptionNotFoundException extends NotFoundException {

    public FeeExemptionNotFoundException() {
        super("FEE_EXEMPTION_NOT_FOUND", "Isenção não encontrada.");
    }
}
