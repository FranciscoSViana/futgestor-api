package com.futgestorapi.plan.adapter.in.web.mapper;

import com.futgestorapi.plan.adapter.in.web.dto.request.UpdateFeePolicyRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.FeePolicyResponse;
import com.futgestorapi.plan.application.command.UpdateFeePolicyCommand;
import com.futgestorapi.plan.application.result.FeePolicyResult;
import com.futgestorapi.plan.domain.model.MidMonthEntryRule;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FeePolicyWebMapperTest {

    private final GroupId group = new GroupId(UUID.randomUUID());

    @Test
    void requestBecomesACommand() {
        UpdateFeePolicyCommand command = FeePolicyWebMapper.toCommand(
                group, new UpdateFeePolicyRequest(true, false, MidMonthEntryRule.FULL), "gestor@it.test");

        assertThat(command.groupId()).isEqualTo(group);
        assertThat(command.goalkeeperExempt()).isTrue();
        assertThat(command.onLeaveCharged()).isFalse();
        assertThat(command.midMonthEntry()).isEqualTo(MidMonthEntryRule.FULL);
        assertThat(command.requestedBy()).isEqualTo("gestor@it.test");
    }

    @Test
    void resultBecomesAResponse() {
        FeePolicyResponse response =
                FeePolicyWebMapper.toResponse(new FeePolicyResult(true, false, MidMonthEntryRule.PRORATED));

        assertThat(response.goalkeeperExempt()).isTrue();
        assertThat(response.onLeaveCharged()).isFalse();
        assertThat(response.midMonthEntry()).isEqualTo(MidMonthEntryRule.PRORATED);
    }
}
