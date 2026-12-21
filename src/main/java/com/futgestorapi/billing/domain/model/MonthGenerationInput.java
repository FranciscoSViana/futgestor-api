package com.futgestorapi.billing.domain.model;

import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Tudo que o motor precisa para gerar as cobranças de um mês. Não faz acesso a banco.
 */
public record MonthGenerationInput(
        GroupId groupId,
        YearMonth month,
        int groupDueDay,
        FeePolicy policy,
        MonthlyFeePlan feePlan,
        List<Surcharge> surcharges,
        List<MemberFeeExemption> exemptions,
        List<BillableMember> members,
        Map<UUID, MemberMonthSetting> settings) {

    public MonthGenerationInput {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(month, "month");
        Objects.requireNonNull(policy, "policy");
        Objects.requireNonNull(feePlan, "feePlan");
        DueDateRule.requireValidDay(groupDueDay);
        surcharges = List.copyOf(surcharges);
        exemptions = List.copyOf(exemptions);
        members = List.copyOf(members);
        settings = Map.copyOf(settings);
    }
}
