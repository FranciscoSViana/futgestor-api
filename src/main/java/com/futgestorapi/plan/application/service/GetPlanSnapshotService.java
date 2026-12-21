package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.port.in.GetPlanSnapshotUseCase;
import com.futgestorapi.plan.application.port.out.ListFeeExemptionsPort;
import com.futgestorapi.plan.application.port.out.ListSurchargesPort;
import com.futgestorapi.plan.application.port.out.LoadFeePolicyPort;
import com.futgestorapi.plan.application.port.out.LoadMonthlyFeePlanPort;
import com.futgestorapi.plan.application.result.PlanSnapshotResult;
import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.PriceSchedule;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GetPlanSnapshotService implements GetPlanSnapshotUseCase {

    private final LoadFeePolicyPort loadFeePolicyPort;
    private final LoadMonthlyFeePlanPort loadMonthlyFeePlanPort;
    private final ListSurchargesPort listSurchargesPort;
    private final ListFeeExemptionsPort listFeeExemptionsPort;

    public GetPlanSnapshotService(
            LoadFeePolicyPort loadFeePolicyPort,
            LoadMonthlyFeePlanPort loadMonthlyFeePlanPort,
            ListSurchargesPort listSurchargesPort,
            ListFeeExemptionsPort listFeeExemptionsPort) {
        this.loadFeePolicyPort = loadFeePolicyPort;
        this.loadMonthlyFeePlanPort = loadMonthlyFeePlanPort;
        this.listSurchargesPort = listSurchargesPort;
        this.listFeeExemptionsPort = listFeeExemptionsPort;
    }

    @Override
    public PlanSnapshotResult execute(GroupId groupId) {
        FeePolicy policy = loadFeePolicyPort.findByGroup(groupId).orElseGet(() -> FeePolicy.defaults(groupId));
        MonthlyFeePlan feePlan = loadMonthlyFeePlanPort.findByGroup(groupId)
                .orElseGet(() -> new MonthlyFeePlan(groupId, PriceSchedule.empty()));
        return new PlanSnapshotResult(
                policy,
                feePlan,
                listSurchargesPort.findByGroup(groupId),
                listFeeExemptionsPort.findByGroup(groupId));
    }
}
