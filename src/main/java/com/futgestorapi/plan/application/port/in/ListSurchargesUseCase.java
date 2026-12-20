package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.result.SurchargeResult;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

public interface ListSurchargesUseCase {

    List<SurchargeResult> execute(GroupId groupId);
}
