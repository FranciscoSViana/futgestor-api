package com.futgestorapi.plan.application.port.out;

import com.futgestorapi.plan.domain.model.FeePolicy;

public interface SaveFeePolicyPort {

    FeePolicy save(FeePolicy policy);
}
