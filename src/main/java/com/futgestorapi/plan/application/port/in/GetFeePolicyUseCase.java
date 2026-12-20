package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.result.FeePolicyResult;
import com.futgestorapi.shared.domain.model.GroupId;

public interface GetFeePolicyUseCase {

    FeePolicyResult execute(GroupId groupId);
}
