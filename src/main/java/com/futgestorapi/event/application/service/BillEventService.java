package com.futgestorapi.event.application.service;

import com.futgestorapi.billing.application.command.EventChargeShareCommand;
import com.futgestorapi.billing.application.command.IssueEventChargesCommand;
import com.futgestorapi.billing.application.port.in.IssueEventChargesUseCase;
import com.futgestorapi.billing.application.result.IssueEventChargesResult;
import com.futgestorapi.event.application.command.BillEventCommand;
import com.futgestorapi.event.application.command.PreviewEventSplitCommand;
import com.futgestorapi.event.application.port.in.BillEventUseCase;
import com.futgestorapi.event.application.port.in.PreviewEventSplitUseCase;
import com.futgestorapi.event.application.result.BillEventResult;
import com.futgestorapi.event.application.result.EventSplitResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Calcula o rateio e pede ao billing que gere as cobranças. Roda numa transação só: se o billing recusar
 * (mês fechado, evento já cobrado), nada é gravado.
 */
@Service
@Transactional
public class BillEventService implements BillEventUseCase {

    private final PreviewEventSplitUseCase previewSplit;
    private final IssueEventChargesUseCase issueEventCharges;

    public BillEventService(PreviewEventSplitUseCase previewSplit, IssueEventChargesUseCase issueEventCharges) {
        this.previewSplit = previewSplit;
        this.issueEventCharges = issueEventCharges;
    }

    @Override
    public BillEventResult execute(BillEventCommand command) {
        EventSplitResult split = previewSplit.execute(
                new PreviewEventSplitCommand(command.groupId(), command.eventId(), command.requestedBy()));

        List<EventChargeShareCommand> shares = split.shares().stream()
                .map(share -> new EventChargeShareCommand(share.memberId(), share.amount()))
                .toList();
        String description = String.format("%s %02d/%02d",
                split.title(), split.date().getDayOfMonth(), split.date().getMonthValue());

        IssueEventChargesResult issued = issueEventCharges.execute(new IssueEventChargesCommand(
                command.groupId(), command.eventId(), description, split.date(), shares, command.requestedBy()));
        return new BillEventResult(issued.chargesCreated(), issued.totalCharged());
    }
}
