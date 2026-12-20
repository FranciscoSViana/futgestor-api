package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.result.SurchargeResult;
import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.domain.model.GroupId;

public interface GetSurchargeUseCase {

    SurchargeResult execute(GroupId groupId, SurchargeId surchargeId);
}
