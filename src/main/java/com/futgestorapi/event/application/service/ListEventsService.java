package com.futgestorapi.event.application.service;

import com.futgestorapi.event.application.command.ListEventsCommand;
import com.futgestorapi.event.application.port.in.ListEventsUseCase;
import com.futgestorapi.event.application.port.out.ListEventsPort;
import com.futgestorapi.event.application.result.EventSummaryResult;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ListEventsService implements ListEventsUseCase {

    private final ManagerAccess managerAccess;
    private final ListEventsPort listEventsPort;

    public ListEventsService(ManagerAccess managerAccess, ListEventsPort listEventsPort) {
        this.managerAccess = managerAccess;
        this.listEventsPort = listEventsPort;
    }

    @Override
    public List<EventSummaryResult> execute(ListEventsCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        return listEventsPort.findByGroup(command.groupId()).stream()
                .map(event -> new EventSummaryResult(
                        event.id().value(), event.type(), event.title(), event.date(), event.totalCost(),
                        event.participants().size()))
                .toList();
    }
}
