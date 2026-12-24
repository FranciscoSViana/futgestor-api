package com.futgestorapi.plan.application.port.out;

import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadMonthlyFeePlanPort {

    Optional<MonthlyFeePlan> findByGroup(GroupId groupId);
}
