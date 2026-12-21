package com.futgestorapi.billing.adapter.in.web.mapper;

import com.futgestorapi.billing.adapter.in.web.dto.request.SetOpeningBalanceRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.SetOpeningBalanceResponse;
import com.futgestorapi.billing.application.command.SetOpeningBalanceCommand;
import com.futgestorapi.billing.application.result.SetOpeningBalanceResult;
import com.futgestorapi.shared.domain.model.GroupId;

public final class OpeningBalanceWebMapper {

    private OpeningBalanceWebMapper() {
    }

    public static SetOpeningBalanceCommand toCommand(
            GroupId groupId, SetOpeningBalanceRequest request, String requestedBy) {
        return new SetOpeningBalanceCommand(groupId, request.memberId(), request.type(), request.amount(),
                request.cutoffDate(), request.note(), requestedBy);
    }

    public static SetOpeningBalanceResponse toResponse(SetOpeningBalanceResult result) {
        return new SetOpeningBalanceResponse(result.memberId(), result.type().name(), result.amount(),
                result.chargeId(), result.entryId(),
                result.referenceMonth() == null ? null : result.referenceMonth().toString(), result.cutoffDate());
    }
}
