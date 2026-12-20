package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.ChangeSurchargeExemptionCommand;
import com.futgestorapi.plan.application.port.in.ChangeSurchargeExemptionUseCase;
import com.futgestorapi.plan.application.port.out.LoadSurchargePort;
import com.futgestorapi.plan.application.port.out.SaveSurchargePort;
import com.futgestorapi.plan.application.result.SurchargeResult;
import com.futgestorapi.plan.domain.exception.SurchargeNotFoundException;
import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@Service
@Transactional
public class ChangeSurchargeExemptionService implements ChangeSurchargeExemptionUseCase {

    private final ManagerAccess managerAccess;
    private final LoadSurchargePort loadSurchargePort;
    private final SaveSurchargePort saveSurchargePort;
    private final Clock clock;

    public ChangeSurchargeExemptionService(
            ManagerAccess managerAccess,
            LoadSurchargePort loadSurchargePort,
            SaveSurchargePort saveSurchargePort,
            Clock clock) {
        this.managerAccess = managerAccess;
        this.loadSurchargePort = loadSurchargePort;
        this.saveSurchargePort = saveSurchargePort;
        this.clock = clock;
    }

    @Override
    public SurchargeResult execute(ChangeSurchargeExemptionCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Surcharge surcharge = loadSurchargePort
                .findByIdAndGroup(command.surchargeId(), command.groupId())
                .orElseThrow(SurchargeNotFoundException::new);
        Surcharge changed = command.action().applyTo(surcharge, command.memberId());
        return SurchargeResult.from(saveSurchargePort.save(changed), YearMonth.now(clock));
    }
}
