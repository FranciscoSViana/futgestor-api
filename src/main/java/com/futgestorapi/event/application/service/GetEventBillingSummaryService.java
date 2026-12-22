package com.futgestorapi.event.application.service;

import com.futgestorapi.billing.application.command.GetEventChargesSummaryCommand;
import com.futgestorapi.billing.application.port.in.GetEventChargesSummaryUseCase;
import com.futgestorapi.billing.application.result.EventChargesSummaryResult;
import com.futgestorapi.event.application.command.GetEventBillingSummaryCommand;
import com.futgestorapi.event.application.port.in.GetEventBillingSummaryUseCase;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.application.result.EventBillingItemResult;
import com.futgestorapi.event.application.result.EventBillingSummaryResult;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventId;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Junta o evento com a situação das cobranças dele no billing: quanto foi cobrado, pago e falta pagar.
 */
@Service
@Transactional(readOnly = true)
public class GetEventBillingSummaryService implements GetEventBillingSummaryUseCase {

    private static final String UNKNOWN_MEMBER = "(membro não encontrado)";

    private final ManagerAccess managerAccess;
    private final LoadEventPort loadEventPort;
    private final GetEventChargesSummaryUseCase chargesSummary;
    private final MemberDirectoryLookup memberDirectory;

    public GetEventBillingSummaryService(
            ManagerAccess managerAccess, LoadEventPort loadEventPort, GetEventChargesSummaryUseCase chargesSummary,
            MemberDirectoryLookup memberDirectory) {
        this.managerAccess = managerAccess;
        this.loadEventPort = loadEventPort;
        this.chargesSummary = chargesSummary;
        this.memberDirectory = memberDirectory;
    }

    @Override
    public EventBillingSummaryResult execute(GetEventBillingSummaryCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Event event = loadEventPort.findByIdAndGroup(new EventId(command.eventId()), command.groupId())
                .orElseThrow(() -> new NotFoundException("EVENT_NOT_FOUND", "Evento não encontrado"));
        EventChargesSummaryResult summary = chargesSummary.execute(
                new GetEventChargesSummaryCommand(command.groupId(), command.eventId(), command.requestedBy()));

        List<MemberName> directory = memberDirectory.findAllOf(command.groupId());
        Map<UUID, String> names = directory.stream()
                .collect(Collectors.toMap(MemberName::memberId, MemberName::fullName, (first, second) -> first));
        List<EventBillingItemResult> items = summary.items().stream()
                .map(item -> new EventBillingItemResult(
                        item.memberId(), names.getOrDefault(item.memberId(), UNKNOWN_MEMBER), item.total(),
                        item.paid(), item.outstanding(), item.status()))
                .sorted(Comparator.comparing(EventBillingItemResult::memberName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        return new EventBillingSummaryResult(
                event.id().value(), event.title(), event.date(), event.totalCost(), summary.billed(), summary.paid(),
                summary.outstanding(), event.totalCost().subtract(summary.billed()), summary.chargeCount(),
                summary.cancelledCount(), items);
    }
}
