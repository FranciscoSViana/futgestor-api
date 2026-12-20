package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.port.in.ListSurchargesUseCase;
import com.futgestorapi.plan.application.port.out.ListSurchargesPort;
import com.futgestorapi.plan.application.result.SurchargeResult;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ListSurchargesService implements ListSurchargesUseCase {

    private final ListSurchargesPort listSurchargesPort;
    private final Clock clock;

    public ListSurchargesService(ListSurchargesPort listSurchargesPort, Clock clock) {
        this.listSurchargesPort = listSurchargesPort;
        this.clock = clock;
    }

    @Override
    public List<SurchargeResult> execute(GroupId groupId) {
        YearMonth currentMonth = YearMonth.now(clock);
        return listSurchargesPort.findByGroup(groupId).stream()
                .map(surcharge -> SurchargeResult.from(surcharge, currentMonth))
                .toList();
    }
}
