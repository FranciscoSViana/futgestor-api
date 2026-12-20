package com.futgestorapi.plan.domain.exception;

import com.futgestorapi.shared.domain.exception.NotFoundException;

public class SurchargeNotFoundException extends NotFoundException {

    public SurchargeNotFoundException() {
        super("SURCHARGE_NOT_FOUND", "Acréscimo não encontrado.");
    }
}
