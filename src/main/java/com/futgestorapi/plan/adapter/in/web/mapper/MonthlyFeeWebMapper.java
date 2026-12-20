package com.futgestorapi.plan.adapter.in.web.mapper;

import com.futgestorapi.plan.adapter.in.web.dto.request.SetMonthlyFeeRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.MonthlyFeePriceResponse;
import com.futgestorapi.plan.adapter.in.web.dto.response.MonthlyFeeResponse;
import com.futgestorapi.plan.application.command.SetMonthlyFeeCommand;
import com.futgestorapi.plan.application.result.MonthlyFeeResult;
import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;

import java.util.List;

public final class MonthlyFeeWebMapper {

    private MonthlyFeeWebMapper() {
    }

    public static SetMonthlyFeeCommand toCommand(GroupId groupId, SetMonthlyFeeRequest request, String requestedBy) {
        return new SetMonthlyFeeCommand(
                groupId,
                YearMonthWebMapper.parse(request.effectiveFrom()),
                Money.of(request.amount()),
                requestedBy);
    }

    public static MonthlyFeeResponse toResponse(MonthlyFeeResult result) {
        List<MonthlyFeePriceResponse> history = result.history().stream()
                .map(price -> new MonthlyFeePriceResponse(
                        YearMonthWebMapper.format(price.effectiveFrom()), price.amount()))
                .toList();
        return new MonthlyFeeResponse(result.currentFee(), history);
    }
}
