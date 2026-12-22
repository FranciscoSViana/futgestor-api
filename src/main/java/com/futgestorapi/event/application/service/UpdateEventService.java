package com.futgestorapi.event.application.service;

import com.futgestorapi.event.application.command.UpdateEventCommand;
import com.futgestorapi.event.application.port.in.UpdateEventUseCase;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.application.port.out.SaveEventPort;
import com.futgestorapi.event.application.result.EventResult;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventId;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UpdateEventService implements UpdateEventUseCase {

    private final ManagerAccess managerAccess;
    private final LoadEventPort loadEventPort;
    private final SaveEventPort saveEventPort;
    private final MemberDirectoryLookup memberDirectory;

    public UpdateEventService(
            ManagerAccess managerAccess, LoadEventPort loadEventPort, SaveEventPort saveEventPort,
            MemberDirectoryLookup memberDirectory) {
        this.managerAccess = managerAccess;
        this.loadEventPort = loadEventPort;
        this.saveEventPort = saveEventPort;
        this.memberDirectory = memberDirectory;
    }

    @Override
    public EventResult execute(UpdateEventCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Event current = loadEventPort.findByIdAndGroup(new EventId(command.eventId()), command.groupId())
                .orElseThrow(() -> new NotFoundException("EVENT_NOT_FOUND", "Evento não encontrado"));
        Event saved = saveEventPort.save(current.withDetails(
                command.type(), command.title(), command.date(), command.location(), command.notes(),
                command.totalCost()));
        return EventResult.from(saved, memberDirectory.findAllOf(command.groupId()));
    }
}
