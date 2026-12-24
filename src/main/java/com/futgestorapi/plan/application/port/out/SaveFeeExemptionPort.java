package com.futgestorapi.plan.application.port.out;

import com.futgestorapi.plan.domain.model.MemberFeeExemption;

public interface SaveFeeExemptionPort {

    MemberFeeExemption save(MemberFeeExemption exemption);
}
