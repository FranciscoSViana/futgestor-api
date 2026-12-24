package com.futgestorapi.plan.application.port.out;

import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadFeePolicyPort {

    Optional<FeePolicy> findByGroup(GroupId groupId);
}
