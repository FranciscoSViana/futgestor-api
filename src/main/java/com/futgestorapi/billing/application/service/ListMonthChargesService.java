package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.port.in.ListMonthChargesUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.result.ChargeLineResult;
import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ListMonthChargesService implements ListMonthChargesUseCase {

    private final ListChargesPort listChargesPort;

    public ListMonthChargesService(ListChargesPort listChargesPort) {
        this.listChargesPort = listChargesPort;
    }

    @Override
    public List<ChargeResult> execute(GroupId groupId, YearMonth month) {
        return listChargesPort.findByGroupAndMonth(groupId, month).stream()
                .map(ListMonthChargesService::toResult)
                .toList();
    }

    static ChargeResult toResult(Charge charge) { // NOVO: visível ao pacote, para a listagem por visibilidade reaproveitar
        return new ChargeResult(
                charge.id().value(),
                charge.memberId(),
                charge.month(),
                charge.dueDate(),
                charge.lines().stream()
                        .map(line -> new ChargeLineResult(line.kind(), line.description(), line.amount()))
                        .toList(),
                charge.total(),
                charge.paidAmount(),
                charge.outstanding(),
                charge.status(),
                charge.adjustsChargeId() == null ? null : charge.adjustsChargeId().value());
    }
}
