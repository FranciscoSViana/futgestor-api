package com.futgestorapi.plan.adapter.in.web.mapper;

import com.futgestorapi.plan.adapter.in.web.dto.request.EndFeeExemptionRequest;
import com.futgestorapi.plan.adapter.in.web.dto.request.GrantFeeExemptionRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.FeeExemptionResponse;
import com.futgestorapi.plan.application.command.EndFeeExemptionCommand;
import com.futgestorapi.plan.application.command.GrantFeeExemptionCommand;
import com.futgestorapi.plan.application.result.FeeExemptionResult;
import com.futgestorapi.plan.domain.model.ExemptionId;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FeeExemptionWebMapperTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    @Test
    void grantRequestBecomesACommandAndOpenEndedStaysNull() {
        GrantFeeExemptionCommand command = FeeExemptionWebMapper.toCommand(
                group, new GrantFeeExemptionRequest(member, "2027-01", null, "Goleiro"), "gestor@it.test");

        assertThat(command.memberId()).isEqualTo(member);
        assertThat(command.from()).isEqualTo(YearMonth.of(2027, 1));
        assertThat(command.until()).isNull();
        assertThat(command.reason()).isEqualTo("Goleiro");
    }

    @Test
    void endRequestBecomesACommand() {
        ExemptionId id = new ExemptionId(UUID.randomUUID());

        EndFeeExemptionCommand command = FeeExemptionWebMapper.toCommand(
                group, id, new EndFeeExemptionRequest("2027-06"), "gestor@it.test");

        assertThat(command.exemptionId()).isEqualTo(id);
        assertThat(command.until()).isEqualTo(YearMonth.of(2027, 6));
    }

    @Test
    void resultBecomesAResponseWithMonthsAsText() {
        UUID id = UUID.randomUUID();
        FeeExemptionResult result = new FeeExemptionResult(
                id, member, YearMonth.of(2027, 1), YearMonth.of(2027, 6), "Goleiro", true);

        FeeExemptionResponse response = FeeExemptionWebMapper.toResponse(result);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.from()).isEqualTo("2027-01");
        assertThat(response.until()).isEqualTo("2027-06");
        assertThat(response.activeNow()).isTrue();
    }
}
