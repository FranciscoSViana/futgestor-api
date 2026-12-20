package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.UpdateFeePolicyCommand;
import com.futgestorapi.plan.application.port.in.UpdateFeePolicyUseCase;
import com.futgestorapi.plan.application.port.out.LoadFeePolicyPort;
import com.futgestorapi.plan.application.port.out.SaveFeePolicyPort;
import com.futgestorapi.plan.application.result.FeePolicyResult;
import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UpdateFeePolicyService implements UpdateFeePolicyUseCase {

    private final ManagerAccess managerAccess;
    private final LoadFeePolicyPort loadFeePolicyPort;
    private final SaveFeePolicyPort saveFeePolicyPort;

    public UpdateFeePolicyService(
            ManagerAccess managerAccess, LoadFeePolicyPort loadFeePolicyPort, SaveFeePolicyPort saveFeePolicyPort) {
        this.managerAccess = managerAccess;
        this.loadFeePolicyPort = loadFeePolicyPort;
        this.saveFeePolicyPort = saveFeePolicyPort;
    }

    @Override
    public FeePolicyResult execute(UpdateFeePolicyCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        FeePolicy updated = loadFeePolicyPort
                .findByGroup(command.groupId())
                .orElseGet(() -> FeePolicy.defaults(command.groupId()))
                .withGoalkeeperExempt(command.goalkeeperExempt())
                .withOnLeaveCharged(command.onLeaveCharged())
                .withMidMonthEntry(command.midMonthEntry());
        return FeePolicyResult.from(saveFeePolicyPort.save(updated));
    }
}
