package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.port.in.GetMyStatementUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.result.MemberStatementResult;
import com.futgestorapi.billing.domain.exception.BillingMemberNotLinkedException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.MyMemberLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class GetMyStatementService implements GetMyStatementUseCase {

    private final MyMemberLookup myMemberLookup;
    private final ListChargesPort listChargesPort;
    private final ListLedgerEntriesPort listLedgerEntriesPort;

    public GetMyStatementService(
            MyMemberLookup myMemberLookup, ListChargesPort listChargesPort, ListLedgerEntriesPort listLedgerEntriesPort) {
        this.myMemberLookup = myMemberLookup;
        this.listChargesPort = listChargesPort;
        this.listLedgerEntriesPort = listLedgerEntriesPort;
    }

    @Override
    public MemberStatementResult execute(GroupId groupId, String requestedBy) {
        UUID memberId = myMemberLookup.findMemberId(groupId, requestedBy)
                .orElseThrow(BillingMemberNotLinkedException::new);
        return MemberStatementAssemblerService.assemble( // NOVO: nome atualizado
                memberId,
                listChargesPort.findByGroupAndMember(groupId, memberId),
                listLedgerEntriesPort.findByGroupAndMember(groupId, memberId));
    }
}
