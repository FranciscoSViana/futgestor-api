package com.futgestorapi.plan.adapter.in.web.mapper;

import com.futgestorapi.plan.adapter.in.web.dto.request.EndFeeExemptionRequest;
import com.futgestorapi.plan.adapter.in.web.dto.request.GrantFeeExemptionRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.FeeExemptionResponse;
import com.futgestorapi.plan.application.command.EndFeeExemptionCommand;
import com.futgestorapi.plan.application.command.GrantFeeExemptionCommand;
import com.futgestorapi.plan.application.result.FeeExemptionResult;
import com.futgestorapi.plan.domain.model.ExemptionId;
import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import com.futgestorapi.shared.domain.model.GroupId;

public final class FeeExemptionWebMapper {

    private FeeExemptionWebMapper() {
    }

    public static GrantFeeExemptionCommand toCommand(
            GroupId groupId, GrantFeeExemptionRequest request, String requestedBy) {
        return new GrantFeeExemptionCommand(
                groupId,
                request.memberId(),
                YearMonthWebMapper.parse(request.from()),
                YearMonthWebMapper.parse(request.until()),
                request.reason(),
                requestedBy);
    }

    public static EndFeeExemptionCommand toCommand(
            GroupId groupId, ExemptionId id, EndFeeExemptionRequest request, String requestedBy) {
        return new EndFeeExemptionCommand(groupId, id, YearMonthWebMapper.parse(request.until()), requestedBy);
    }

    public static FeeExemptionResponse toResponse(FeeExemptionResult result) {
        return new FeeExemptionResponse(
                result.id(),
                result.memberId(),
                YearMonthWebMapper.format(result.from()),
                YearMonthWebMapper.format(result.until()),
                result.reason(),
                result.activeNow());
    }
}
