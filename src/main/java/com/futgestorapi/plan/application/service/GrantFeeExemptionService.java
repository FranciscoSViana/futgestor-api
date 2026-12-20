package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.GrantFeeExemptionCommand;
import com.futgestorapi.plan.application.port.in.GrantFeeExemptionUseCase;
import com.futgestorapi.plan.application.port.out.SaveFeeExemptionPort;
import com.futgestorapi.plan.application.result.FeeExemptionResult;
import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@Service
@Transactional
public class GrantFeeExemptionService implements GrantFeeExemptionUseCase {

    private final ManagerAccess managerAccess;
    private final SaveFeeExemptionPort saveFeeExemptionPort;
    private final Clock clock;

    public GrantFeeExemptionService(
            ManagerAccess managerAccess, SaveFeeExemptionPort saveFeeExemptionPort, Clock clock) {
        this.managerAccess = managerAccess;
        this.saveFeeExemptionPort = saveFeeExemptionPort;
        this.clock = clock;
    }

    @Override
    public FeeExemptionResult execute(GrantFeeExemptionCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        YearMonth currentMonth = YearMonth.now(clock);
        YearMonth from = command.from() != null ? command.from() : currentMonth;
        MemberFeeExemption exemption = MemberFeeExemption.grant(
                command.groupId(), command.memberId(), from, command.until(), command.reason());
        return FeeExemptionResult.from(saveFeeExemptionPort.save(exemption), currentMonth);
    }
}
