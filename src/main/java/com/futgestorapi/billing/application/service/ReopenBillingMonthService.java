package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ReopenBillingMonthCommand;
import com.futgestorapi.billing.application.port.in.ReopenBillingMonthUseCase;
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
public class ReopenBillingMonthService implements ReopenBillingMonthUseCase {

    private final ManagerAccess managerAccess;
    private final LoadMonthClosurePort loadMonthClosurePort;
    private final SaveMonthClosurePort saveMonthClosurePort;

    public ReopenBillingMonthService(
            ManagerAccess managerAccess, LoadMonthClosurePort loadMonthClosurePort,
            SaveMonthClosurePort saveMonthClosurePort) {
        this.managerAccess = managerAccess;
        this.loadMonthClosurePort = loadMonthClosurePort;
        this.saveMonthClosurePort = saveMonthClosurePort;
    }

    @Override
    public BillingMonthResult execute(ReopenBillingMonthCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        MonthClosure current = loadMonthClosurePort.find(command.groupId(), command.month())
                .orElseThrow(() -> new BusinessRuleException(
                        "MONTH_NOT_CLOSED", "O mês " + command.month() + " não está fechado."));
        MonthClosure reopened = current.reopen(command.reason(), command.requestedBy(), Instant.now());
        saveMonthClosurePort.save(reopened, MonthClosureEvent.recording(MonthClosureAction.REOPEN, reopened));
        return BillingMonthResult.from(reopened);
    }
}
