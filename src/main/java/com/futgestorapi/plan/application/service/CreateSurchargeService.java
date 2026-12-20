package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.CreateSurchargeCommand;
import com.futgestorapi.plan.application.port.in.CreateSurchargeUseCase;
import com.futgestorapi.plan.application.port.out.SaveSurchargePort;
import com.futgestorapi.plan.application.result.SurchargeResult;
import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@Service
@Transactional
public class CreateSurchargeService implements CreateSurchargeUseCase {

    private final ManagerAccess managerAccess;
    private final SaveSurchargePort saveSurchargePort;
    private final Clock clock;

    public CreateSurchargeService(ManagerAccess managerAccess, SaveSurchargePort saveSurchargePort, Clock clock) {
        this.managerAccess = managerAccess;
        this.saveSurchargePort = saveSurchargePort;
        this.clock = clock;
    }

    @Override
    public SurchargeResult execute(CreateSurchargeCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        YearMonth currentMonth = YearMonth.now(clock);
        YearMonth first = command.firstMonth() != null ? command.firstMonth() : currentMonth;
        Surcharge surcharge =
                Surcharge.create(command.groupId(), command.name(), command.amount(), first, command.recurring());
        return SurchargeResult.from(saveSurchargePort.save(surcharge), currentMonth);
    }
}
