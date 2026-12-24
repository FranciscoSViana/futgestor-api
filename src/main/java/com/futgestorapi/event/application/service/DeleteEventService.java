package com.futgestorapi.event.application.service;

import com.futgestorapi.billing.application.command.GetEventChargesSummaryCommand;
import com.futgestorapi.billing.application.port.in.GetEventChargesSummaryUseCase;
import com.futgestorapi.billing.application.result.EventChargesSummaryResult;
import com.futgestorapi.event.application.command.DeleteEventCommand;
import com.futgestorapi.event.application.port.in.DeleteEventUseCase;
import com.futgestorapi.event.application.port.out.DeleteEventPort;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.domain.exception.EventHasChargesException;
import com.futgestorapi.event.domain.model.EventId;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Só apaga evento que nunca gerou cobrança. Cobranças canceladas também contam: elas continuam no histórico e
 * apontam para o evento. O banco também recusa, mas aqui a resposta é clara (409).
 */
@Service
@Transactional
public class DeleteEventService implements DeleteEventUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(DeleteEventService.class);

    private final ManagerAccess managerAccess;
    private final LoadEventPort loadEventPort;
    private final GetEventChargesSummaryUseCase chargesSummary;
    private final DeleteEventPort deleteEventPort;

    public DeleteEventService(
            ManagerAccess managerAccess, LoadEventPort loadEventPort, GetEventChargesSummaryUseCase chargesSummary,
            DeleteEventPort deleteEventPort) {
        this.managerAccess = managerAccess;
        this.loadEventPort = loadEventPort;
        this.chargesSummary = chargesSummary;
        this.deleteEventPort = deleteEventPort;
    }

    @Override
    public void execute(DeleteEventCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        EventId id = new EventId(command.eventId());
        loadEventPort.findByIdAndGroup(id, command.groupId())
                .orElseThrow(() -> new NotFoundException("EVENT_NOT_FOUND", "Evento não encontrado"));

        EventChargesSummaryResult summary = chargesSummary.execute(
                new GetEventChargesSummaryCommand(command.groupId(), command.eventId(), command.requestedBy()));
        if (summary.chargeCount() > 0 || summary.cancelledCount() > 0) {
            throw new EventHasChargesException();
        }

        deleteEventPort.deleteByIdAndGroup(id, command.groupId());
        LOG.info("Evento excluído: grupo={}, evento={}", command.groupId().value(), command.eventId());
    }
}
