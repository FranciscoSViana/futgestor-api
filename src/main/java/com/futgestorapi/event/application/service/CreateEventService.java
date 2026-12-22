package com.futgestorapi.event.application.service;

import com.futgestorapi.event.application.command.CreateEventCommand;
import com.futgestorapi.event.application.port.in.CreateEventUseCase;
import com.futgestorapi.event.application.port.out.SaveEventPort;
import com.futgestorapi.event.application.result.EventResult;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CreateEventService implements CreateEventUseCase {

    private final ManagerAccess managerAccess;
    private final SaveEventPort saveEventPort;

    public CreateEventService(ManagerAccess managerAccess, SaveEventPort saveEventPort) {
        this.managerAccess = managerAccess;
        this.saveEventPort = saveEventPort;
    }

    @Override
    public EventResult execute(CreateEventCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Event event = Event.create(
                command.groupId(), command.type(), command.title(), command.date(), command.location(),
                command.notes(), command.totalCost());
        return EventResult.from(saveEventPort.save(event), List.of());
    }
}
