package com.futgestorapi.plan.application.result;

import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.plan.domain.model.Surcharge;

import java.util.List;
import java.util.Objects;

/**
 * Tudo do plano do grupo que a cobrança precisa para gerar um mês. Uso interno entre módulos: carrega objetos de
 * domínio e não deve ser exposto pela API web.
 */
public record PlanSnapshotResult(
        FeePolicy policy,
        MonthlyFeePlan feePlan,
        List<Surcharge> surcharges,
        List<MemberFeeExemption> exemptions) {

    public PlanSnapshotResult {
        Objects.requireNonNull(policy, "policy");
        Objects.requireNonNull(feePlan, "feePlan");
        surcharges = List.copyOf(surcharges);
        exemptions = List.copyOf(exemptions);
    }
}
