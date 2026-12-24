package com.futgestorapi.plan.application.port.out;

import com.futgestorapi.plan.domain.model.ExemptionId;
import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadFeeExemptionPort {

    Optional<MemberFeeExemption> findByIdAndGroup(ExemptionId id, GroupId groupId);
}
