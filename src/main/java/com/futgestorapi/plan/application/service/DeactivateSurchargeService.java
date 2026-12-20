package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.DeactivateSurchargeCommand;
import com.futgestorapi.plan.application.port.in.DeactivateSurchargeUseCase;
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
public class DeactivateSurchargeService implements DeactivateSurchargeUseCase {

    private final ManagerAccess managerAccess;
    private final LoadSurchargePort loadSurchargePort;
    private final SaveSurchargePort saveSurchargePort;
    private final Clock clock;

    public DeactivateSurchargeService(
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
    public SurchargeResult execute(DeactivateSurchargeCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        YearMonth currentMonth = YearMonth.now(clock);
        YearMonth from = command.fromMonth() != null ? command.fromMonth() : currentMonth;
        Surcharge surcharge = loadSurchargePort
                .findByIdAndGroup(command.surchargeId(), command.groupId())
                .orElseThrow(SurchargeNotFoundException::new);
        return SurchargeResult.from(saveSurchargePort.save(surcharge.deactivateFrom(from, currentMonth)), currentMonth);
    }
}
