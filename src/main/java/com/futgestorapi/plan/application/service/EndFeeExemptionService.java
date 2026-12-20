package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.EndFeeExemptionCommand;
import com.futgestorapi.plan.application.port.in.EndFeeExemptionUseCase;
import com.futgestorapi.plan.application.port.out.LoadFeeExemptionPort;
import com.futgestorapi.plan.application.port.out.SaveFeeExemptionPort;
import com.futgestorapi.plan.application.result.FeeExemptionResult;
import com.futgestorapi.plan.domain.exception.FeeExemptionNotFoundException;
import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@Service
@Transactional
public class EndFeeExemptionService implements EndFeeExemptionUseCase {

    private final ManagerAccess managerAccess;
    private final LoadFeeExemptionPort loadFeeExemptionPort;
    private final SaveFeeExemptionPort saveFeeExemptionPort;
    private final Clock clock;

    public EndFeeExemptionService(
            ManagerAccess managerAccess,
            LoadFeeExemptionPort loadFeeExemptionPort,
            SaveFeeExemptionPort saveFeeExemptionPort,
            Clock clock) {
        this.managerAccess = managerAccess;
        this.loadFeeExemptionPort = loadFeeExemptionPort;
        this.saveFeeExemptionPort = saveFeeExemptionPort;
        this.clock = clock;
    }

    @Override
    public FeeExemptionResult execute(EndFeeExemptionCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        YearMonth currentMonth = YearMonth.now(clock);
        MemberFeeExemption exemption = loadFeeExemptionPort
                .findByIdAndGroup(command.exemptionId(), command.groupId())
                .orElseThrow(FeeExemptionNotFoundException::new);
        MemberFeeExemption ended = exemption.endAt(command.until(), currentMonth);
        return FeeExemptionResult.from(saveFeeExemptionPort.save(ended), currentMonth);
    }
}
