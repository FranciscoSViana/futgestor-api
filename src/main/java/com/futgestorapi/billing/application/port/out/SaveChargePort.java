package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.Charge;

import java.util.List;

public interface SaveChargePort {

    Charge save(Charge charge);

    /**
     * Grava todas ou nenhuma.
     */
    List<Charge> saveAll(List<Charge> charges);
}
