package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.AdjustSurchargeAmountCommand;
import com.futgestorapi.plan.application.port.in.AdjustSurchargeAmountUseCase;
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
public class AdjustSurchargeAmountService implements AdjustSurchargeAmountUseCase {

    private final ManagerAccess managerAccess;
    private final LoadSurchargePort loadSurchargePort;
    private final SaveSurchargePort saveSurchargePort;
    private final Clock clock;

    public AdjustSurchargeAmountService(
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
    public SurchargeResult execute(AdjustSurchargeAmountCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        YearMonth currentMonth = YearMonth.now(clock);
        YearMonth from = command.effectiveFrom() != null ? command.effectiveFrom() : currentMonth;
        Surcharge surcharge = loadSurchargePort
                .findByIdAndGroup(command.surchargeId(), command.groupId())
                .orElseThrow(SurchargeNotFoundException::new);
        Surcharge adjusted = surcharge.adjustAmount(from, command.amount(), currentMonth);
        return SurchargeResult.from(saveSurchargePort.save(adjusted), currentMonth);
    }
}
