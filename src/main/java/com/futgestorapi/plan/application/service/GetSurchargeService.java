package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.port.in.GetSurchargeUseCase;
import com.futgestorapi.plan.application.port.out.LoadSurchargePort;
import com.futgestorapi.plan.application.result.SurchargeResult;
import com.futgestorapi.plan.domain.exception.SurchargeNotFoundException;
import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@Service
@Transactional(readOnly = true)
public class GetSurchargeService implements GetSurchargeUseCase {

    private final LoadSurchargePort loadSurchargePort;
    private final Clock clock;

    public GetSurchargeService(LoadSurchargePort loadSurchargePort, Clock clock) {
        this.loadSurchargePort = loadSurchargePort;
        this.clock = clock;
    }

    @Override
    public SurchargeResult execute(GroupId groupId, SurchargeId surchargeId) {
        return loadSurchargePort
                .findByIdAndGroup(surchargeId, groupId)
                .map(surcharge -> SurchargeResult.from(surcharge, YearMonth.now(clock)))
                .orElseThrow(SurchargeNotFoundException::new);
    }
}
