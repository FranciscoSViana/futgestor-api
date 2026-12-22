package com.futgestorapi.event.application.service;

import com.futgestorapi.event.application.command.PreviewEventSplitCommand;
import com.futgestorapi.event.application.port.in.PreviewEventSplitUseCase;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.application.result.EventShareResult;
import com.futgestorapi.event.application.result.EventSplitResult;
import com.futgestorapi.event.domain.model.*;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PreviewEventSplitService implements PreviewEventSplitUseCase {

    private final ManagerAccess managerAccess;
    private final LoadEventPort loadEventPort;
    private final MemberDirectoryLookup memberDirectory;

    public PreviewEventSplitService(
            ManagerAccess managerAccess, LoadEventPort loadEventPort, MemberDirectoryLookup memberDirectory) {
        this.managerAccess = managerAccess;
        this.loadEventPort = loadEventPort;
        this.memberDirectory = memberDirectory;
    }

    @Override
    public EventSplitResult execute(PreviewEventSplitCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Event event = loadEventPort.findByIdAndGroup(new EventId(command.eventId()), command.groupId())
                .orElseThrow(() -> new NotFoundException("EVENT_NOT_FOUND", "Evento não encontrado"));

        Map<UUID, String> names = memberDirectory.findAllOf(command.groupId()).stream()
                .collect(Collectors.toMap(MemberName::memberId, MemberName::fullName, (first, second) -> first));
        List<EventParticipant> ordered = event.participants().stream()
                .sorted(Comparator.comparing(
                        (EventParticipant participant) -> names.getOrDefault(participant.memberId(), ""),
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
        Map<UUID, BigDecimal> weights = ordered.stream()
                .collect(Collectors.toMap(EventParticipant::memberId, EventParticipant::weight));

        List<EventShare> shares = EventSplit.split(event.totalCost(), ordered);
        List<EventShareResult> results = shares.stream()
                .map(share -> new EventShareResult(
                        share.memberId(),
                        names.getOrDefault(share.memberId(), "(membro não encontrado)"),
                        weights.get(share.memberId()),
                        share.amount()))
                .toList();
        return new EventSplitResult(event.id().value(), event.title(), event.date(), event.totalCost(), results);
    }
}
