package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.port.out.ListFeeExemptionsPort;
import com.futgestorapi.plan.application.port.out.ListSurchargesPort;
import com.futgestorapi.plan.application.port.out.LoadFeePolicyPort;
import com.futgestorapi.plan.application.port.out.LoadMonthlyFeePlanPort;
import com.futgestorapi.plan.application.result.PlanSnapshotResult;
import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetPlanSnapshotServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth JAN = YearMonth.of(2027, 1);

    private final LoadFeePolicyPort loadPolicy = mock(LoadFeePolicyPort.class);
    private final LoadMonthlyFeePlanPort loadFeePlan = mock(LoadMonthlyFeePlanPort.class);
    private final ListSurchargesPort listSurcharges = mock(ListSurchargesPort.class);
    private final ListFeeExemptionsPort listExemptions = mock(ListFeeExemptionsPort.class);

    private final GetPlanSnapshotService service =
            new GetPlanSnapshotService(loadPolicy, loadFeePlan, listSurcharges, listExemptions);

    @Test
    void usesDefaultsWhenGroupHasNoPolicyOrFee() {
        when(loadPolicy.findByGroup(GROUP)).thenReturn(Optional.empty());
        when(loadFeePlan.findByGroup(GROUP)).thenReturn(Optional.empty());
        when(listSurcharges.findByGroup(GROUP)).thenReturn(List.of());
        when(listExemptions.findByGroup(GROUP)).thenReturn(List.of());

        PlanSnapshotResult result = service.execute(GROUP);

        assertThat(result.policy()).isEqualTo(FeePolicy.defaults(GROUP));
        assertThat(result.feePlan().feeFor(JAN)).isEmpty();
        assertThat(result.surcharges()).isEmpty();
        assertThat(result.exemptions()).isEmpty();
    }

    @Test
    void passesStoredDataThrough() {
        FeePolicy policy = FeePolicy.defaults(GROUP).withGoalkeeperExempt(false);
        MonthlyFeePlan plan = MonthlyFeePlan.start(GROUP, Money.of("70.00"), JAN);
        Surcharge surcharge = Surcharge.create(GROUP, "Churrasco", Money.of("15.00"), JAN, false);
        MemberFeeExemption exemption = MemberFeeExemption.grant(GROUP, UUID.randomUUID(), JAN, null, "bolsa");
        when(loadPolicy.findByGroup(GROUP)).thenReturn(Optional.of(policy));
        when(loadFeePlan.findByGroup(GROUP)).thenReturn(Optional.of(plan));
        when(listSurcharges.findByGroup(GROUP)).thenReturn(List.of(surcharge));
        when(listExemptions.findByGroup(GROUP)).thenReturn(List.of(exemption));

        PlanSnapshotResult result = service.execute(GROUP);

        assertThat(result.policy()).isEqualTo(policy);
        assertThat(result.feePlan()).isEqualTo(plan);
        assertThat(result.surcharges()).containsExactly(surcharge);
        assertThat(result.exemptions()).containsExactly(exemption);
    }
}
