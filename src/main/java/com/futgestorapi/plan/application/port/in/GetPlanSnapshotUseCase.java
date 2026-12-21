package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.result.PlanSnapshotResult;
import com.futgestorapi.shared.domain.model.GroupId;

public interface GetPlanSnapshotUseCase {

    PlanSnapshotResult execute(GroupId groupId);
}
