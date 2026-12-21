package com.futgestorapi.integration;

import com.futgestorapi.billing.application.command.GenerateMonthChargesCommand;
import com.futgestorapi.billing.application.command.RegenerateMonthChargesCommand;
import com.futgestorapi.billing.application.port.in.GenerateMonthChargesUseCase;
import com.futgestorapi.billing.application.port.in.RegenerateMonthChargesUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.result.RegenerateMonthChargesResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.plan.application.command.SetMonthlyFeeCommand;
import com.futgestorapi.plan.application.port.in.SetMonthlyFeeUseCase;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BillingRegenerationIntegrationTest extends EndpointTestSupport {

    private static final YearMonth JAN = YearMonth.of(2027, 1);

    @Autowired
    private SaveMemberPort saveMemberPort;
    @Autowired
    private SetMonthlyFeeUseCase setMonthlyFee;
    @Autowired
    private GenerateMonthChargesUseCase generate;
    @Autowired
    private RegenerateMonthChargesUseCase regenerate;
    @Autowired
    private ListChargesPort listCharges;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private record Scenario(Tenant tenant, GroupId group, Member member) {
    }

    private Scenario monthGeneratedAt60() {
        Tenant tenant = newTenant();
        GroupId group = new GroupId(tenant.groupId());
        Member member = saveMemberPort.save(Member.register(
                group, "Jogador de Linha", null, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null));
        setFee(tenant, group, "60.00");
        generate.execute(new GenerateMonthChargesCommand(group, JAN, tenant.managerEmail()));
        return new Scenario(tenant, group, member);
    }

    private void setFee(Tenant tenant, GroupId group, String amount) {
        setMonthlyFee.execute(new SetMonthlyFeeCommand(group, JAN, Money.of(amount), tenant.managerEmail()));
    }

    private RegenerateMonthChargesResult regenerate(Scenario scenario, boolean chargeDifference) {
        return regenerate.execute(new RegenerateMonthChargesCommand(
                scenario.group(), JAN, chargeDifference, null, scenario.tenant().managerEmail()));
    }

    private void markAsPaid(Scenario scenario, String amount) {
        Charge original = listCharges.findByGroupAndMember(scenario.group(), scenario.member().id().value()).get(0);
        jdbcTemplate.update("UPDATE charge SET paid_amount = ? WHERE id = ?",
                new BigDecimal(amount), original.id().value());
    }

    @Test
    void unpaidChargeIsRecalculatedInTheDatabase() {
        Scenario scenario = monthGeneratedAt60();
        setFee(scenario.tenant(), scenario.group(), "70.00");

        RegenerateMonthChargesResult result = regenerate(scenario, false);

        assertThat(result.recalculated()).isEqualTo(1);
        List<Charge> stored = listCharges.findByGroupAndMember(scenario.group(), scenario.member().id().value());
        assertThat(stored).hasSize(1);
        assertThat(stored.get(0).total()).isEqualByComparingTo("70.00");
        assertThat(stored.get(0).lines()).hasSize(1);
    }

    @Test
    void paidChargeGetsALinkedAdjustmentAndRerunDoesNotDuplicateIt() {
        Scenario scenario = monthGeneratedAt60();
        markAsPaid(scenario, "60.00");
        setFee(scenario.tenant(), scenario.group(), "70.00");

        RegenerateMonthChargesResult first = regenerate(scenario, true);

        assertThat(first.adjustmentsCreated()).isEqualTo(1);
        List<Charge> stored = listCharges.findByGroupAndMember(scenario.group(), scenario.member().id().value());
        assertThat(stored).hasSize(2);
        Charge original = stored.stream().filter(c -> c.adjustsChargeId() == null).findFirst().orElseThrow();
        Charge adjustment = stored.stream().filter(c -> c.adjustsChargeId() != null).findFirst().orElseThrow();
        assertThat(original.total()).isEqualByComparingTo("60.00");
        assertThat(adjustment.total()).isEqualByComparingTo("10.00");
        assertThat(adjustment.adjustsChargeId()).isEqualTo(original.id());

        RegenerateMonthChargesResult second = regenerate(scenario, true);

        assertThat(second.adjustmentsCreated()).isZero();
        assertThat(listCharges.findByGroupAndMember(scenario.group(), scenario.member().id().value())).hasSize(2);
    }

    @Test
    void paidChargeIsUntouchedWhenManagerDoesNotChargeTheDifference() {
        Scenario scenario = monthGeneratedAt60();
        markAsPaid(scenario, "60.00");
        setFee(scenario.tenant(), scenario.group(), "70.00");

        RegenerateMonthChargesResult result = regenerate(scenario, false);

        assertThat(result.adjustmentsCreated()).isZero();
        List<Charge> stored = listCharges.findByGroupAndMember(scenario.group(), scenario.member().id().value());
        assertThat(stored).hasSize(1);
        assertThat(stored.get(0).total()).isEqualByComparingTo("60.00");
    }
}
