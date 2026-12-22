package com.futgestorapi.event.application.service;

import com.futgestorapi.event.application.command.SetEventParticipantsCommand;
import com.futgestorapi.event.application.port.in.SetEventParticipantsUseCase;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.application.port.out.SaveEventPort;
import com.futgestorapi.event.application.result.EventResult;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventId;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class SetEventParticipantsService implements SetEventParticipantsUseCase {

    private final ManagerAccess managerAccess;
    private final LoadEventPort loadEventPort;
    private final SaveEventPort saveEventPort;
    private final MemberDirectoryLookup memberDirectory;

    public SetEventParticipantsService(
            ManagerAccess managerAccess, LoadEventPort loadEventPort, SaveEventPort saveEventPort,
            MemberDirectoryLookup memberDirectory) {
        this.managerAccess = managerAccess;
        this.loadEventPort = loadEventPort;
        this.saveEventPort = saveEventPort;
        this.memberDirectory = memberDirectory;
    }

    @Override
    public EventResult execute(SetEventParticipantsCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Event current = loadEventPort.findByIdAndGroup(new EventId(command.eventId()), command.groupId())
                .orElseThrow(() -> new NotFoundException("EVENT_NOT_FOUND", "Evento não encontrado"));

        List<MemberName> directory = memberDirectory.findAllOf(command.groupId());
        Set<UUID> knownMembers = directory.stream().map(MemberName::memberId).collect(Collectors.toSet());
        boolean anyUnknown = command.participants().stream()
                .anyMatch(participant -> !knownMembers.contains(participant.memberId()));
        if (anyUnknown) {
            throw new BusinessRuleException("EVENT_MEMBER_NOT_FOUND",
                    "Há participante que não pertence ao grupo");
        }

        Event saved = saveEventPort.save(current.withParticipants(command.participants()));
        return EventResult.from(saved, directory);
    }
}
