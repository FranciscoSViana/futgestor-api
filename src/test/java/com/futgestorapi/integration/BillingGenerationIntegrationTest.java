package com.futgestorapi.integration;

import com.futgestorapi.billing.application.command.GenerateMonthChargesCommand;
import com.futgestorapi.billing.application.port.in.GenerateMonthChargesUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.result.GenerateMonthChargesResult;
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

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BillingGenerationIntegrationTest extends EndpointTestSupport {

    private static final YearMonth JAN = YearMonth.of(2027, 1);
    private static final LocalDate VETERAN = LocalDate.of(2020, 1, 1);

    @Autowired
    private SaveMemberPort saveMemberPort;
    @Autowired
    private SetMonthlyFeeUseCase setMonthlyFee;
    @Autowired
    private GenerateMonthChargesUseCase generate;
    @Autowired
    private ListChargesPort listCharges;

    private Member register(GroupId group, String name, MemberPosition position) {
        return saveMemberPort.save(Member.register(group, name, null, position, VETERAN, null));
    }

    @Test
    void generatesPersistsAndIsIdempotent() {
        Tenant tenant = newTenant();
        GroupId group = new GroupId(tenant.groupId());
        Member regular = register(group, "Jogador de Linha", MemberPosition.OUTFIELD);
        register(group, "Goleiro Isento", MemberPosition.GOALKEEPER);
        saveMemberPort.save(register(group, "Ex Membro", MemberPosition.OUTFIELD).deactivate());
        setMonthlyFee.execute(new SetMonthlyFeeCommand(group, JAN, Money.of("70.00"), tenant.managerEmail()));

        GenerateMonthChargesResult first =
                generate.execute(new GenerateMonthChargesCommand(group, JAN, tenant.managerEmail()));

        assertThat(first.created()).isEqualTo(1);
        List<Charge> stored = listCharges.findByGroupAndMonth(group, JAN);
        assertThat(stored).hasSize(1);

        GenerateMonthChargesResult second =
                generate.execute(new GenerateMonthChargesCommand(group, JAN, tenant.managerEmail()));

        assertThat(second.created()).isZero();
        assertThat(second.alreadyIssued()).isEqualTo(1);
        assertThat(listCharges.findByGroupAndMonth(group, JAN)).hasSize(1);
        assertThat(stored).extracting(Charge::memberId).contains(regular.id().value());
    }

    @Test
    void storedChargeKeepsAmountDueDateAndLines() {
        Tenant tenant = newTenant();
        GroupId group = new GroupId(tenant.groupId());
        Member regular = register(group, "Jogador de Linha", MemberPosition.OUTFIELD);
        setMonthlyFee.execute(new SetMonthlyFeeCommand(group, JAN, Money.of("70.00"), tenant.managerEmail()));

        generate.execute(new GenerateMonthChargesCommand(group, JAN, tenant.managerEmail()));

        List<Charge> stored = listCharges.findByGroupAndMember(group, regular.id().value());
        assertThat(stored).hasSize(1);
        Charge charge = stored.get(0);
        assertThat(charge.total()).isEqualByComparingTo("70.00");
        assertThat(charge.dueDate()).isEqualTo(LocalDate.of(2027, 1, 10));
        assertThat(charge.lines()).hasSize(1);
        assertThat(charge.cancelled()).isFalse();
    }

    @Test
    void nonManagerCannotGenerateAndChargesStayIsolatedByGroup() {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        GroupId group = new GroupId(tenant.groupId());
        GroupId otherGroup = new GroupId(other.groupId());
        register(group, "Jogador de Linha", MemberPosition.OUTFIELD);
        setMonthlyFee.execute(new SetMonthlyFeeCommand(group, JAN, Money.of("70.00"), tenant.managerEmail()));

        assertThatThrownBy(() ->
                generate.execute(new GenerateMonthChargesCommand(group, JAN, tenant.memberEmail())))
                .isInstanceOf(RuntimeException.class);
        generate.execute(new GenerateMonthChargesCommand(group, JAN, tenant.managerEmail()));

        assertThat(listCharges.findByGroupAndMonth(group, JAN)).hasSize(1);
        assertThat(listCharges.findByGroupAndMonth(otherGroup, JAN)).isEmpty();
    }
}
