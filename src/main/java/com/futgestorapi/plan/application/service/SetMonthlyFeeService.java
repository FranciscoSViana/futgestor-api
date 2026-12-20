package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.SetMonthlyFeeCommand;
import com.futgestorapi.plan.application.port.in.SetMonthlyFeeUseCase;
import com.futgestorapi.plan.application.port.out.LoadMonthlyFeePlanPort;
import com.futgestorapi.plan.application.port.out.SaveMonthlyFeePlanPort;
import com.futgestorapi.plan.application.result.MonthlyFeeResult;
import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@Service
@Transactional
public class SetMonthlyFeeService implements SetMonthlyFeeUseCase {

    private final ManagerAccess managerAccess;
    private final LoadMonthlyFeePlanPort loadMonthlyFeePlanPort;
    private final SaveMonthlyFeePlanPort saveMonthlyFeePlanPort;
    private final Clock clock;

    public SetMonthlyFeeService(
            ManagerAccess managerAccess,
            LoadMonthlyFeePlanPort loadMonthlyFeePlanPort,
            SaveMonthlyFeePlanPort saveMonthlyFeePlanPort,
            Clock clock) {
        this.managerAccess = managerAccess;
        this.loadMonthlyFeePlanPort = loadMonthlyFeePlanPort;
        this.saveMonthlyFeePlanPort = saveMonthlyFeePlanPort;
        this.clock = clock;
    }

    @Override
    public MonthlyFeeResult execute(SetMonthlyFeeCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        YearMonth currentMonth = YearMonth.now(clock);
        YearMonth from = command.effectiveFrom() != null ? command.effectiveFrom() : currentMonth;
        MonthlyFeePlan plan = loadMonthlyFeePlanPort
                .findByGroup(command.groupId())
                .map(existing -> existing.adjust(from, command.amount(), currentMonth))
                .orElseGet(() -> MonthlyFeePlan.start(command.groupId(), command.amount(), from));
        return MonthlyFeeResult.from(saveMonthlyFeePlanPort.save(plan), currentMonth);
    }
}
