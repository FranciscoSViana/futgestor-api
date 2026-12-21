package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GenerateMonthChargesCommand;
import com.futgestorapi.billing.application.port.in.GenerateMonthChargesUseCase;
import com.futgestorapi.billing.application.result.GenerateMonthChargesResult;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GenerateMonthChargesService implements GenerateMonthChargesUseCase {

    private final ManagerAccess managerAccess;
    private final MonthChargesIssuingService issuing;

    public GenerateMonthChargesService(ManagerAccess managerAccess, MonthChargesIssuingService issuing) {
        this.managerAccess = managerAccess;
        this.issuing = issuing;
    }

    @Override
    public GenerateMonthChargesResult execute(GenerateMonthChargesCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        return issuing.issue(command.groupId(), command.month());
    }
}
