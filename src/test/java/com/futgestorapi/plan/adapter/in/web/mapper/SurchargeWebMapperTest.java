package com.futgestorapi.plan.adapter.in.web.mapper;

import com.futgestorapi.plan.adapter.in.web.dto.request.ChangeSurchargeExemptionRequest;
import com.futgestorapi.plan.adapter.in.web.dto.request.CreateSurchargeRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.SurchargeResponse;
import com.futgestorapi.plan.application.command.ChangeSurchargeExemptionCommand;
import com.futgestorapi.plan.application.command.CreateSurchargeCommand;
import com.futgestorapi.plan.application.result.SurchargePriceResult;
import com.futgestorapi.plan.application.result.SurchargeResult;
import com.futgestorapi.plan.domain.model.SurchargeExemptionAction;
import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SurchargeWebMapperTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final SurchargeId surchargeId = new SurchargeId(UUID.randomUUID());

    @Test
    void createRequestBecomesACommand() {
        CreateSurchargeCommand command = SurchargeWebMapper.toCommand(
                group,
                new CreateSurchargeRequest("Churrasco", new BigDecimal("10"), "2026-12", false),
                "gestor@it.test");

        assertThat(command.groupId()).isEqualTo(group);
        assertThat(command.name()).isEqualTo("Churrasco");
        assertThat(command.amount()).isEqualTo(Money.of("10"));
        assertThat(command.firstMonth()).isEqualTo(YearMonth.of(2026, 12));
        assertThat(command.recurring()).isFalse();
        assertThat(command.requestedBy()).isEqualTo("gestor@it.test");
    }

    @Test
    void exemptionRequestKeepsTheMemberAndAction() {
        UUID member = UUID.randomUUID();

        ChangeSurchargeExemptionCommand command = SurchargeWebMapper.toCommand(
                group,
                surchargeId,
                new ChangeSurchargeExemptionRequest(member, SurchargeExemptionAction.EXEMPT),
                "gestor@it.test");

        assertThat(command.surchargeId()).isEqualTo(surchargeId);
        assertThat(command.memberId()).isEqualTo(member);
        assertThat(command.action()).isEqualTo(SurchargeExemptionAction.EXEMPT);
    }

    @Test
    void resultBecomesAResponseWithMonthsAsText() {
        UUID member = UUID.randomUUID();
        SurchargeResult result = new SurchargeResult(
                surchargeId.value(),
                "Churrasco",
                false,
                YearMonth.of(2026, 12),
                null,
                false,
                new BigDecimal("10.00"),
                List.of(new SurchargePriceResult(YearMonth.of(2026, 12), new BigDecimal("10.00"))),
                List.of(member));

        SurchargeResponse response = SurchargeWebMapper.toResponse(result);

        assertThat(response.firstMonth()).isEqualTo("2026-12");
        assertThat(response.inactiveFrom()).isNull();
        assertThat(response.amountHistory().get(0).effectiveFrom()).isEqualTo("2026-12");
        assertThat(response.exemptMembers()).containsExactly(member);
    }
}
