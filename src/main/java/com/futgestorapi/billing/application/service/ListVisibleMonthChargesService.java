package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.port.in.ListVisibleMonthChargesUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MyMemberLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ListVisibleMonthChargesService implements ListVisibleMonthChargesUseCase {

    private final ManagerAccess managerAccess;
    private final MyMemberLookup myMemberLookup;
    private final ListChargesPort listChargesPort;

    public ListVisibleMonthChargesService(
            ManagerAccess managerAccess, MyMemberLookup myMemberLookup, ListChargesPort listChargesPort) {
        this.managerAccess = managerAccess;
        this.myMemberLookup = myMemberLookup;
        this.listChargesPort = listChargesPort;
    }

    @Override
    public List<ChargeResult> execute(GroupId groupId, YearMonth month, String requestedBy) {
        List<Charge> charges = managerAccess.isManager(requestedBy, groupId)
                ? listChargesPort.findByGroupAndMonth(groupId, month)
                : ownChargesOf(groupId, month, requestedBy);
        return charges.stream().map(ListMonthChargesService::toResult).toList();
    }

    /**
     * Para quem não é gestor, nem chega a carregar as cobranças dos outros: busca só as do próprio cadastro.
     */
    private List<Charge> ownChargesOf(GroupId groupId, YearMonth month, String requestedBy) {
        UUID memberId = myMemberLookup.findMemberId(groupId, requestedBy).orElse(null);
        if (memberId == null) {
            return List.of();
        }
        return listChargesPort.findByGroupAndMember(groupId, memberId).stream()
                .filter(charge -> charge.month().equals(month))
                .toList();
    }
}
