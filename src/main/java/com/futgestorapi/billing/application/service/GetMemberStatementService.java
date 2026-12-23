package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetMemberStatementCommand;
import com.futgestorapi.billing.application.port.in.GetMemberStatementUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.result.MemberStatementResult;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GetMemberStatementService implements GetMemberStatementUseCase {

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

        return MemberStatementAssemblerService.assemble( // NOVO: nome atualizado
                command.memberId(),
                listChargesPort.findByGroupAndMember(command.groupId(), command.memberId()),
                listLedgerEntriesPort.findByGroupAndMember(command.groupId(), command.memberId()));
    }
}
