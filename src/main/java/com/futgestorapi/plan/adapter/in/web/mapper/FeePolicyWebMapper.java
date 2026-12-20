package com.futgestorapi.plan.adapter.in.web.mapper;

import com.futgestorapi.plan.adapter.in.web.dto.request.UpdateFeePolicyRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.FeePolicyResponse;
import com.futgestorapi.plan.application.command.UpdateFeePolicyCommand;
import com.futgestorapi.plan.application.result.FeePolicyResult;
import com.futgestorapi.shared.domain.model.GroupId;

public final class FeePolicyWebMapper {

    private FeePolicyWebMapper() {
    }

    public static UpdateFeePolicyCommand toCommand(GroupId groupId, UpdateFeePolicyRequest request, String requestedBy) {
        return new UpdateFeePolicyCommand(
                groupId,
                request.goalkeeperExempt(),
                request.onLeaveCharged(),
                request.midMonthEntry(),
                requestedBy);
    }

    public static FeePolicyResponse toResponse(FeePolicyResult result) {
        return new FeePolicyResponse(result.goalkeeperExempt(), result.onLeaveCharged(), result.midMonthEntry());
    }
}
