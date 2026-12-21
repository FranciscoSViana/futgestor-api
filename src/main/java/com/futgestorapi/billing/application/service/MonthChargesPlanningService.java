package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.port.out.ListMemberMonthSettingsPort;
import com.futgestorapi.billing.application.port.out.LoadBillingSettingsPort;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.plan.application.port.in.GetPlanSnapshotUseCase;
import com.futgestorapi.plan.application.result.PlanSnapshotResult;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Calcula como o mês deve ficar hoje (plano, membros e decisões do gestor), sem gravar nada. Participa da transação
 * de quem chama. Usado pela geração e pela regeneração com reajuste.
 */
@Service
public class MonthChargesPlanningService {

    private final GetPlanSnapshotUseCase getPlanSnapshot;
    private final BillableMemberLookup memberLookup;
    private final LoadBillingSettingsPort loadBillingSettingsPort;
    private final ListMemberMonthSettingsPort listMemberMonthSettingsPort;

    public MonthChargesPlanningService(
            GetPlanSnapshotUseCase getPlanSnapshot,
            BillableMemberLookup memberLookup,
            LoadBillingSettingsPort loadBillingSettingsPort,
            ListMemberMonthSettingsPort listMemberMonthSettingsPort) {
        this.getPlanSnapshot = getPlanSnapshot;
        this.memberLookup = memberLookup;
        this.loadBillingSettingsPort = loadBillingSettingsPort;
        this.listMemberMonthSettingsPort = listMemberMonthSettingsPort;
    }

    public List<Charge> planMonth(GroupId groupId, YearMonth month) {
        int dueDay = loadBillingSettingsPort.findByGroup(groupId)
                .orElseGet(() -> BillingSettings.defaults(groupId))
                .dueDay();
        PlanSnapshotResult plan = getPlanSnapshot.execute(groupId);
        Map<UUID, MemberMonthSetting> settings = listMemberMonthSettingsPort.findByGroupAndMonth(groupId, month)
                .stream()
                .collect(Collectors.toMap(MemberMonthSetting::memberId, Function.identity()));

        return MonthChargeGenerator.generate(new MonthGenerationInput(
                groupId,
                month,
                dueDay,
                plan.policy(),
                plan.feePlan(),
                plan.surcharges(),
                plan.exemptions(),
                memberLookup.findAllOf(groupId),
                settings));
    }
}
