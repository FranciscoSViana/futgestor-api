package com.futgestorapi.plan.adapter.in.web.mapper;

import com.futgestorapi.plan.adapter.in.web.dto.request.AdjustSurchargeAmountRequest;
import com.futgestorapi.plan.adapter.in.web.dto.request.ChangeSurchargeExemptionRequest;
import com.futgestorapi.plan.adapter.in.web.dto.request.CreateSurchargeRequest;
import com.futgestorapi.plan.adapter.in.web.dto.request.DeactivateSurchargeRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.SurchargePriceResponse;
import com.futgestorapi.plan.adapter.in.web.dto.response.SurchargeResponse;
import com.futgestorapi.plan.application.command.AdjustSurchargeAmountCommand;
import com.futgestorapi.plan.application.command.ChangeSurchargeExemptionCommand;
import com.futgestorapi.plan.application.command.CreateSurchargeCommand;
import com.futgestorapi.plan.application.command.DeactivateSurchargeCommand;
import com.futgestorapi.plan.application.result.SurchargeResult;
import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;

import java.util.List;

public final class SurchargeWebMapper {

    private SurchargeWebMapper() {
    }

    public static CreateSurchargeCommand toCommand(GroupId groupId, CreateSurchargeRequest request, String requestedBy) {
        return new CreateSurchargeCommand(
                groupId,
                request.name(),
                Money.of(request.amount()),
                YearMonthWebMapper.parse(request.firstMonth()),
                request.recurring(),
                requestedBy);
    }

    public static AdjustSurchargeAmountCommand toCommand(
            GroupId groupId, SurchargeId id, AdjustSurchargeAmountRequest request, String requestedBy) {
        return new AdjustSurchargeAmountCommand(
                groupId,
                id,
                YearMonthWebMapper.parse(request.effectiveFrom()),
                Money.of(request.amount()),
                requestedBy);
    }

    public static DeactivateSurchargeCommand toCommand(
            GroupId groupId, SurchargeId id, DeactivateSurchargeRequest request, String requestedBy) {
        return new DeactivateSurchargeCommand(
                groupId, id, YearMonthWebMapper.parse(request.fromMonth()), requestedBy);
    }

    public static ChangeSurchargeExemptionCommand toCommand(
            GroupId groupId, SurchargeId id, ChangeSurchargeExemptionRequest request, String requestedBy) {
        return new ChangeSurchargeExemptionCommand(groupId, id, request.memberId(), request.action(), requestedBy);
    }

    public static SurchargeResponse toResponse(SurchargeResult result) {
        List<SurchargePriceResponse> history = result.amountHistory().stream()
                .map(price -> new SurchargePriceResponse(
                        YearMonthWebMapper.format(price.effectiveFrom()), price.amount()))
                .toList();
        return new SurchargeResponse(
                result.id(),
                result.name(),
                result.recurring(),
                YearMonthWebMapper.format(result.firstMonth()),
                YearMonthWebMapper.format(result.inactiveFrom()),
                result.deactivated(),
                result.currentAmount(),
                history,
                result.exemptMembers());
    }
}
