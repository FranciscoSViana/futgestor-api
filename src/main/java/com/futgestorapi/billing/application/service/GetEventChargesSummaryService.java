package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetEventChargesSummaryCommand;
import com.futgestorapi.billing.application.port.in.GetEventChargesSummaryUseCase;
import com.futgestorapi.billing.application.port.out.ListEventChargesPort;
import com.futgestorapi.billing.application.result.EventChargeItemResult;
import com.futgestorapi.billing.application.result.EventChargesSummaryResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Situação das cobranças de um evento. Cobranças canceladas só entram na contagem, não nos valores.
 */
@Service
@Transactional(readOnly = true)
public class GetEventChargesSummaryService implements GetEventChargesSummaryUseCase {

    private final ManagerAccess managerAccess;
    private final ListEventChargesPort listEventChargesPort;

    public GetEventChargesSummaryService(ManagerAccess managerAccess, ListEventChargesPort listEventChargesPort) {
        this.managerAccess = managerAccess;
        this.listEventChargesPort = listEventChargesPort;
    }

    @Override
    public EventChargesSummaryResult execute(GetEventChargesSummaryCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        List<Charge> all = listEventChargesPort.findByGroupAndEvent(command.groupId(), command.eventId());
        List<Charge> active = all.stream().filter(charge -> !charge.cancelled()).toList();

        List<EventChargeItemResult> items = active.stream()
                .map(charge -> new EventChargeItemResult(
                        charge.memberId(), charge.total(), charge.paidAmount(), charge.outstanding(),
                        charge.status().name()))
                .toList();
        return new EventChargesSummaryResult(
                command.eventId(), active.size(), all.size() - active.size(),
                sum(items, EventChargeItemResult::total),
                sum(items, EventChargeItemResult::paid),
                sum(items, EventChargeItemResult::outstanding),
                items);
    }

    private static BigDecimal sum(
            List<EventChargeItemResult> items, java.util.function.Function<EventChargeItemResult, BigDecimal> value) {
        return items.stream().map(value).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
