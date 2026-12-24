package com.futgestorapi.plan.application.port.out;

import com.futgestorapi.plan.domain.model.MonthlyFeePlan;

public interface SaveMonthlyFeePlanPort {

    MonthlyFeePlan save(MonthlyFeePlan plan);
}
