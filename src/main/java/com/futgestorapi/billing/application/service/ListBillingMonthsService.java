package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ListBillingMonthsCommand;
import com.futgestorapi.billing.application.port.in.ListBillingMonthsUseCase;
import com.futgestorapi.billing.application.port.out.ListMonthClosureEventsPort;
import com.futgestorapi.billing.application.port.out.LoadMonthClosurePort;
import com.futgestorapi.billing.application.result.BillingMonthEventResult;
import com.futgestorapi.billing.application.result.BillingMonthResult;
import com.futgestorapi.billing.application.result.BillingMonthsResult;
import com.futgestorapi.billing.domain.model.MonthClosure;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;

@Service
@Transactional(readOnly = true)
public class ListBillingMonthsService implements ListBillingMonthsUseCase {

    private final ManagerAccess managerAccess;
    private final LoadMonthClosurePort loadMonthClosurePort;
    private final ListMonthClosureEventsPort listMonthClosureEventsPort;

    public ListBillingMonthsService(
            ManagerAccess managerAccess, LoadMonthClosurePort loadMonthClosurePort,
            ListMonthClosureEventsPort listMonthClosureEventsPort) {
        this.managerAccess = managerAccess;
        this.loadMonthClosurePort = loadMonthClosurePort;
        this.listMonthClosureEventsPort = listMonthClosureEventsPort;
    }

    @Override
    public BillingMonthsResult execute(ListBillingMonthsCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        return new BillingMonthsResult(
                loadMonthClosurePort.findByGroup(command.groupId()).stream()
                        .sorted(Comparator.comparing(MonthClosure::month).reversed())
                        .map(BillingMonthResult::from)
                        .toList(),
                listMonthClosureEventsPort.findEventsByGroup(command.groupId()).stream()
                        .map(BillingMonthEventResult::from)
                        .toList());
    }
}
