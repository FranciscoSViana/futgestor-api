package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetMemberStatementCommand;
import com.futgestorapi.billing.application.port.in.GetMemberStatementUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.result.MemberStatementResult;
import com.futgestorapi.billing.application.result.StatementChargeResult;
import com.futgestorapi.billing.application.result.StatementEntryResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.MemberCredit;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class GetMemberStatementService implements GetMemberStatementUseCase {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final ManagerAccess managerAccess;
    private final ListChargesPort listChargesPort;
    private final ListLedgerEntriesPort listLedgerEntriesPort;

    public GetMemberStatementService(
            ManagerAccess managerAccess, ListChargesPort listChargesPort, ListLedgerEntriesPort listLedgerEntriesPort) {
        this.managerAccess = managerAccess;
        this.listChargesPort = listChargesPort;
        this.listLedgerEntriesPort = listLedgerEntriesPort;
    }

    @Override
    public MemberStatementResult execute(GetMemberStatementCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        List<Charge> charges = listChargesPort.findByGroupAndMember(command.groupId(), command.memberId());
        List<LedgerEntry> entries = listLedgerEntriesPort.findByGroupAndMember(command.groupId(), command.memberId());

        List<Charge> active = charges.stream().filter(charge -> !charge.cancelled()).toList();
        BigDecimal totalCharged = sum(active.stream().map(Charge::total).toList());
        BigDecimal totalPaid = sum(active.stream().map(Charge::paidAmount).toList());
        BigDecimal totalOutstanding = sum(active.stream().map(Charge::outstanding).toList());
        BigDecimal creditBalance = MemberCredit.balance(entries);

        return new MemberStatementResult(
                command.memberId(), totalCharged, totalPaid, totalOutstanding, creditBalance,
                charges.stream().map(GetMemberStatementService::toResult).toList(),
                entries.stream().map(GetMemberStatementService::toResult).toList());
    }

    private static BigDecimal sum(List<BigDecimal> values) {
        return values.stream().reduce(ZERO, BigDecimal::add);
    }

    private static StatementChargeResult toResult(Charge charge) {
        return new StatementChargeResult(
                charge.id().value(), charge.month(), charge.dueDate(), charge.total(), charge.paidAmount(),
                charge.outstanding(), charge.status(), charge.adjustsChargeId() != null);
    }

    private static StatementEntryResult toResult(LedgerEntry entry) {
        return new StatementEntryResult(
                entry.id().value(), entry.kind(), entry.amount(), entry.signedAmount(), entry.occurredOn(),
                entry.method(), entry.note(), entry.chargeId(), entry.reversesEntryId());
    }
}
