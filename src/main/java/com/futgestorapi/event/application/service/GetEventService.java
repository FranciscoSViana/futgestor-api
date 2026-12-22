package com.futgestorapi.event.application.service;

import com.futgestorapi.event.application.command.GetEventCommand;
import com.futgestorapi.event.application.port.in.GetEventUseCase;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.application.result.EventResult;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventId;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GetEventService implements GetEventUseCase {

    private final ManagerAccess managerAccess;
    private final LoadEventPort loadEventPort;
    private final MemberDirectoryLookup memberDirectory;

    public GetEventService(
            ManagerAccess managerAccess, LoadEventPort loadEventPort, MemberDirectoryLookup memberDirectory) {
        this.managerAccess = managerAccess;
        this.loadEventPort = loadEventPort;
        this.memberDirectory = memberDirectory;
    }

    @Override
    public EventResult execute(GetEventCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Event event = loadEventPort.findByIdAndGroup(new EventId(command.eventId()), command.groupId())
                .orElseThrow(() -> new NotFoundException("EVENT_NOT_FOUND", "Evento não encontrado"));
        return EventResult.from(event, memberDirectory.findAllOf(command.groupId()));
    }
}
