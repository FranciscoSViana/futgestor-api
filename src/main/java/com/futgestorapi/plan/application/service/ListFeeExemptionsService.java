package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.port.in.ListFeeExemptionsUseCase;
import com.futgestorapi.plan.application.port.out.ListFeeExemptionsPort;
import com.futgestorapi.plan.application.result.FeeExemptionResult;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ListFeeExemptionsService implements ListFeeExemptionsUseCase {

    private final ListFeeExemptionsPort listFeeExemptionsPort;
    private final Clock clock;

    public ListFeeExemptionsService(ListFeeExemptionsPort listFeeExemptionsPort, Clock clock) {
        this.listFeeExemptionsPort = listFeeExemptionsPort;
        this.clock = clock;
    }

    @Override
    public List<FeeExemptionResult> execute(GroupId groupId, UUID memberId) {
        YearMonth currentMonth = YearMonth.now(clock);
        return listFeeExemptionsPort.findByGroup(groupId).stream()
                .filter(exemption -> memberId == null || exemption.memberId().equals(memberId))
                .map(exemption -> FeeExemptionResult.from(exemption, currentMonth))
                .toList();
    }
}
