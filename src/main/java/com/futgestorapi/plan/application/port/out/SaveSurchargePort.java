package com.futgestorapi.plan.application.port.out;

import com.futgestorapi.plan.domain.model.Surcharge;

public interface SaveSurchargePort {

    Surcharge save(Surcharge surcharge);
}
