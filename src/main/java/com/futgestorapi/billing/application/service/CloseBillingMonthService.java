package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.CloseBillingMonthCommand;
import com.futgestorapi.billing.application.port.in.CloseBillingMonthUseCase;
import com.futgestorapi.billing.application.port.out.LoadMonthClosurePort;
import com.futgestorapi.billing.application.port.out.SaveMonthClosurePort;
import com.futgestorapi.billing.application.result.BillingMonthResult;
import com.futgestorapi.billing.domain.model.MonthClosure;
import com.futgestorapi.billing.domain.model.MonthClosureAction;
import com.futgestorapi.billing.domain.model.MonthClosureEvent;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class CloseBillingMonthService implements CloseBillingMonthUseCase {

    private final ManagerAccess managerAccess;
    private final LoadMonthClosurePort loadMonthClosurePort;
    private final SaveMonthClosurePort saveMonthClosurePort;

    public CloseBillingMonthService(
            ManagerAccess managerAccess, LoadMonthClosurePort loadMonthClosurePort,
            SaveMonthClosurePort saveMonthClosurePort) {
        this.managerAccess = managerAccess;
        this.loadMonthClosurePort = loadMonthClosurePort;
        this.saveMonthClosurePort = saveMonthClosurePort;
    }

    @Override
    public BillingMonthResult execute(CloseBillingMonthCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        boolean alreadyClosed = loadMonthClosurePort.find(command.groupId(), command.month())
                .map(MonthClosure::isClosed)
                .orElse(false);
        if (alreadyClosed) {
            throw new BusinessRuleException("MONTH_ALREADY_CLOSED", "O mês " + command.month() + " já está fechado.");
        }
        MonthClosure closed = MonthClosure.close(
                command.groupId(), command.month(), command.reason(), command.requestedBy(), Instant.now());
        saveMonthClosurePort.save(closed, MonthClosureEvent.recording(MonthClosureAction.CLOSE, closed));
        return BillingMonthResult.from(closed);
    }
}
