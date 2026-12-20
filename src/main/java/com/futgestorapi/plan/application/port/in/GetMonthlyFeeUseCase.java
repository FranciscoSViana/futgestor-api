package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.result.MonthlyFeeResult;
import com.futgestorapi.shared.domain.model.GroupId;

public interface GetMonthlyFeeUseCase {

    MonthlyFeeResult execute(GroupId groupId);
}
