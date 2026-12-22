package com.futgestorapi.billing.adapter.in.web.mapper;

import com.futgestorapi.billing.adapter.in.web.dto.request.SetOpeningBalanceRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.ImportOpeningBalancesResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.ImportRowErrorResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.SetOpeningBalanceResponse;
import com.futgestorapi.billing.application.command.GenerateOpeningBalanceTemplateCommand;
import com.futgestorapi.billing.application.command.ImportOpeningBalancesCommand;
import com.futgestorapi.billing.application.command.SetOpeningBalanceCommand;
import com.futgestorapi.billing.application.result.ImportOpeningBalancesResult;
import com.futgestorapi.billing.application.result.SetOpeningBalanceResult;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;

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

    public static ImportOpeningBalancesCommand toImportCommand(
            GroupId groupId, LocalDate cutoffDate, byte[] content, boolean confirm, String expectedSha256,
            String requestedBy) {
        return new ImportOpeningBalancesCommand(groupId, cutoffDate, content, confirm, expectedSha256, requestedBy);
    }

    public static ImportOpeningBalancesResponse toResponse(ImportOpeningBalancesResult result) {
        return new ImportOpeningBalancesResponse(result.valid(), result.confirmed(), result.fileSha256(),
                result.rows(), result.skipped(), result.debtCount(), result.creditCount(), result.totalDebt(),
                result.totalCredit(),
                result.errors().stream()
                        .map(error -> new ImportRowErrorResponse(error.line(), error.code(), error.message()))
                        .toList());
    }

    public static GenerateOpeningBalanceTemplateCommand toTemplateCommand(GroupId groupId, String requestedBy) {
        return new GenerateOpeningBalanceTemplateCommand(groupId, requestedBy);
    }
}
