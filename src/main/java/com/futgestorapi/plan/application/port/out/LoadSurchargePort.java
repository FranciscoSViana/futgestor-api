package com.futgestorapi.plan.application.port.out;

import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadSurchargePort {

    Optional<Surcharge> findByIdAndGroup(SurchargeId id, GroupId groupId);
}
