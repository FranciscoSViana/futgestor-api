package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.port.in.GetMonthlyFeeUseCase;
import com.futgestorapi.plan.application.port.out.LoadMonthlyFeePlanPort;
import com.futgestorapi.plan.application.result.MonthlyFeeResult;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@Service
@Transactional(readOnly = true)
public class GetMonthlyFeeService implements GetMonthlyFeeUseCase {

    private final LoadMonthlyFeePlanPort loadMonthlyFeePlanPort;
    private final Clock clock;

    public GetMonthlyFeeService(LoadMonthlyFeePlanPort loadMonthlyFeePlanPort, Clock clock) {
        this.loadMonthlyFeePlanPort = loadMonthlyFeePlanPort;
        this.clock = clock;
    }

    @Override
    public MonthlyFeeResult execute(GroupId groupId) {
        YearMonth currentMonth = YearMonth.now(clock);
        return loadMonthlyFeePlanPort
                .findByGroup(groupId)
                .map(plan -> MonthlyFeeResult.from(plan, currentMonth))
                .orElseGet(MonthlyFeeResult::empty);
    }
}
