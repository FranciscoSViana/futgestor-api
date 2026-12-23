package com.futgestorapi.billing.adapter.in.web.mapper;

import com.futgestorapi.billing.adapter.in.web.dto.request.RecordPaymentRequest;
import com.futgestorapi.billing.adapter.in.web.dto.request.ReverseLedgerEntryRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.*;
import com.futgestorapi.billing.application.command.CancelChargeCommand;
import com.futgestorapi.billing.application.command.GetMemberStatementCommand;
import com.futgestorapi.billing.application.command.RecordPaymentCommand;
import com.futgestorapi.billing.application.command.ReverseLedgerEntryCommand;
import com.futgestorapi.billing.application.result.*;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.UUID;

public final class LedgerWebMapper {

    private LedgerWebMapper() {
    }

    public static RecordPaymentCommand toCommand(GroupId groupId, RecordPaymentRequest request, String requestedBy) {
        return new RecordPaymentCommand(groupId, request.memberId(), request.chargeId(), request.amount(),
                request.occurredOn(), request.method(), request.note(), requestedBy);
    }

    /**
     * O corpo do estorno é opcional: sem corpo vale a data de hoje e nenhuma observação.
     */
    public static ReverseLedgerEntryCommand toCommand(
            GroupId groupId, UUID entryId, ReverseLedgerEntryRequest request, String requestedBy) {
        return new ReverseLedgerEntryCommand(groupId, entryId,
                request == null ? null : request.occurredOn(),
                request == null ? null : request.note(),
                requestedBy);
    }

    public static CancelChargeCommand toCancelCommand(GroupId groupId, UUID chargeId, String requestedBy) {
        return new CancelChargeCommand(groupId, chargeId, requestedBy);
    }

    public static GetMemberStatementCommand toStatementCommand(GroupId groupId, UUID memberId, String requestedBy) {
        return new GetMemberStatementCommand(groupId, memberId, requestedBy);
    }

    public static RecordPaymentResponse toResponse(RecordPaymentResult result) {
        return new RecordPaymentResponse(result.memberId(), result.chargeId(), result.appliedToCharge(),
                result.addedToCredit(), result.chargeStatus() == null ? null : result.chargeStatus().name(),
                result.chargeOutstanding());
    }

    public static ReverseLedgerEntryResponse toResponse(ReverseLedgerEntryResult result) {
        return new ReverseLedgerEntryResponse(result.reversalId(), result.reversedEntryId(), result.memberId(),
                result.amount(), result.chargeId(),
                result.chargeStatus() == null ? null : result.chargeStatus().name(), result.chargeOutstanding());
    }

    public static CancelChargeResponse toResponse(CancelChargeResult result) {
        return new CancelChargeResponse(result.chargeId(), result.status().name());
    }

    public static MemberStatementResponse toResponse(MemberStatementResult result) {
        return new MemberStatementResponse(result.memberId(), result.totalCharged(), result.totalPaid(),
                result.totalOutstanding(), result.creditBalance(),
                result.charges().stream().map(LedgerWebMapper::toResponse).toList(),
                result.entries().stream().map(LedgerWebMapper::toResponse).toList());
    }

    private static StatementChargeResponse toResponse(StatementChargeResult charge) {
        return new StatementChargeResponse(charge.id(), charge.month().toString(), charge.dueDate(), charge.total(),
                charge.paidAmount(), charge.outstanding(), charge.status().name(), charge.adjustment());
    }

    private static StatementEntryResponse toResponse(StatementEntryResult entry) {
        return new StatementEntryResponse(entry.id(), entry.kind().name(), entry.amount(), entry.signedAmount(),
                entry.occurredOn(), entry.method() == null ? null : entry.method().name(), // NOVO: estorno pode não ter forma
                entry.note(), entry.chargeId(), entry.reversesEntryId());
    }
}
