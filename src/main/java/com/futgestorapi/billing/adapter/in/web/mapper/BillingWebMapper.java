package com.futgestorapi.billing.adapter.in.web.mapper;

import com.futgestorapi.billing.adapter.in.web.dto.request.RegenerateMonthChargesRequest;
import com.futgestorapi.billing.adapter.in.web.dto.request.SetMemberMonthSettingRequest;
import com.futgestorapi.billing.adapter.in.web.dto.request.UpdateBillingSettingsRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.ChargeLineResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.ChargeResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.GenerateMonthChargesResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.RegenerateMonthChargesResponse;
import com.futgestorapi.billing.application.command.GenerateMonthChargesCommand;
import com.futgestorapi.billing.application.command.RegenerateMonthChargesCommand;
import com.futgestorapi.billing.application.command.SetMemberMonthSettingCommand;
import com.futgestorapi.billing.application.command.UpdateBillingSettingsCommand;
import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.billing.application.result.GenerateMonthChargesResult;
import com.futgestorapi.billing.application.result.RegenerateMonthChargesResult;
import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.UUID;

public final class BillingWebMapper {

    private BillingWebMapper() {
    }

    public static GenerateMonthChargesCommand toGenerateCommand(GroupId groupId, String month, String requestedBy) {
        return new GenerateMonthChargesCommand(groupId, YearMonthWebMapper.parse(month), requestedBy);
    }

    public static RegenerateMonthChargesCommand toRegenerateCommand(
            GroupId groupId, String month, RegenerateMonthChargesRequest request, String requestedBy) {
        return new RegenerateMonthChargesCommand(
                groupId,
                YearMonthWebMapper.parse(month),
                Boolean.TRUE.equals(request.chargeDifference()),
                request.adjustmentDueDate(),
                requestedBy);
    }

    public static SetMemberMonthSettingCommand toSettingCommand(
            GroupId groupId, String month, UUID memberId, SetMemberMonthSettingRequest request, String requestedBy) {
        return new SetMemberMonthSettingCommand(
                groupId,
                YearMonthWebMapper.parse(month),
                memberId,
                request.treatment(),
                request.dueDay(),
                request.billableDays(),
                requestedBy);
    }

    public static UpdateBillingSettingsCommand toSettingsCommand(
            GroupId groupId, UpdateBillingSettingsRequest request, String requestedBy) {
        return new UpdateBillingSettingsCommand(groupId, request.dueDay(), requestedBy);
    }

    public static GenerateMonthChargesResponse toResponse(GenerateMonthChargesResult result) {
        return new GenerateMonthChargesResponse(
                YearMonthWebMapper.format(result.month()),
                result.created(),
                result.alreadyIssued(),
                result.totalCreated());
    }

    public static RegenerateMonthChargesResponse toResponse(RegenerateMonthChargesResult result) {
        return new RegenerateMonthChargesResponse(
                YearMonthWebMapper.format(result.month()),
                result.recalculated(),
                result.adjustmentsCreated(),
                result.totalAdjustments(),
                result.keptAsIs());
    }

    public static ChargeResponse toResponse(ChargeResult result) {
        return new ChargeResponse(
                result.id(),
                result.memberId(),
                YearMonthWebMapper.format(result.month()),
                result.dueDate(),
                result.lines().stream()
                        .map(line -> new ChargeLineResponse(line.kind().name(), line.description(), line.amount()))
                        .toList(),
                result.total(),
                result.paidAmount(),
                result.outstanding(),
                result.status().name(),
                result.adjustsChargeId());
    }
}
