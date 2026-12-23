package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.result.MemberStatementResult;
import com.futgestorapi.billing.application.result.StatementChargeResult;
import com.futgestorapi.billing.application.result.StatementEntryResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.MemberCredit;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Monta o extrato a partir das cobranças e dos lançamentos. Compartilhado pelo extrato do gestor e pelo do próprio
 * membro, para os dois calcularem exatamente igual. Auxiliar sem estado e sem anotação de bean: o nome termina em
 * "Service" só porque a regra de pastas do ArchUnit exige isso para tudo que mora em {@code application.service}.
 */
final class MemberStatementAssemblerService { // NOVO: renomeada

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private MemberStatementAssemblerService() {
    }

    static MemberStatementResult assemble(UUID memberId, List<Charge> charges, List<LedgerEntry> entries) {
        List<Charge> active = charges.stream().filter(charge -> !charge.cancelled()).toList();
        BigDecimal totalCharged = sum(active.stream().map(Charge::total).toList());
        BigDecimal totalPaid = sum(active.stream().map(Charge::paidAmount).toList());
        BigDecimal totalOutstanding = sum(active.stream().map(Charge::outstanding).toList());
        BigDecimal creditBalance = MemberCredit.balance(entries);

        return new MemberStatementResult(
                memberId, totalCharged, totalPaid, totalOutstanding, creditBalance,
                charges.stream().map(MemberStatementAssemblerService::toResult).toList(),
                entries.stream().map(MemberStatementAssemblerService::toResult).toList());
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
