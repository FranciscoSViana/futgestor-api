package com.futgestorapi.billing.adapter.in.web.mapper;

import com.futgestorapi.billing.adapter.in.web.dto.request.CloseBillingMonthRequest;
import com.futgestorapi.billing.adapter.in.web.dto.request.ReopenBillingMonthRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.BillingMonthEventResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.BillingMonthResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.BillingMonthsResponse;
import com.futgestorapi.billing.application.command.CloseBillingMonthCommand;
import com.futgestorapi.billing.application.command.ListBillingMonthsCommand;
import com.futgestorapi.billing.application.command.ReopenBillingMonthCommand;
import com.futgestorapi.billing.application.result.BillingMonthResult;
import com.futgestorapi.billing.application.result.BillingMonthsResult;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;

public final class BillingMonthWebMapper {

    private BillingMonthWebMapper() {
    }

    /**
     * Mês malformado lança DateTimeParseException, que o GlobalExceptionHandler já trata.
     */
    public static YearMonth parseMonth(String month) {
        return YearMonth.parse(month);
    }

    public static CloseBillingMonthCommand toCloseCommand(
            GroupId groupId, String month, CloseBillingMonthRequest request, String requestedBy) {
        return new CloseBillingMonthCommand(
                groupId, parseMonth(month), request == null ? null : request.reason(), requestedBy);
    }

    public static ReopenBillingMonthCommand toReopenCommand(
            GroupId groupId, String month, ReopenBillingMonthRequest request, String requestedBy) {
        return new ReopenBillingMonthCommand(groupId, parseMonth(month), request.reason(), requestedBy);
    }

    public static ListBillingMonthsCommand toListCommand(GroupId groupId, String requestedBy) {
        return new ListBillingMonthsCommand(groupId, requestedBy);
    }

    public static BillingMonthResponse toResponse(BillingMonthResult result) {
        return new BillingMonthResponse(result.month().toString(), result.status().name(), result.changedAt(),
                result.changedBy(), result.reason());
    }

    public static BillingMonthsResponse toResponse(BillingMonthsResult result) {
        return new BillingMonthsResponse(
                result.months().stream().map(BillingMonthWebMapper::toResponse).toList(),
                result.history().stream()
                        .map(event -> new BillingMonthEventResponse(event.month().toString(), event.action().name(),
                                event.reason(), event.performedBy(), event.performedAt()))
                        .toList());
    }
}
