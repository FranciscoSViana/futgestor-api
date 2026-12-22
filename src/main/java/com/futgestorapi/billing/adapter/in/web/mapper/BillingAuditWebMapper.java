package com.futgestorapi.billing.adapter.in.web.mapper;

import com.futgestorapi.billing.adapter.in.web.dto.response.AuditEntryResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.AuditTrailResponse;
import com.futgestorapi.billing.application.command.GetAuditTrailCommand;
import com.futgestorapi.billing.application.result.AuditTrailResult;
import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;

public final class BillingAuditWebMapper {

    private BillingAuditWebMapper() {
    }

    /**
     * Data inválida vira DateTimeParseException, que o tratador global responde com 400.
     */
    public static GetAuditTrailCommand toCommand(
            GroupId groupId, String from, String to, String action, String requestedBy) {
        return new GetAuditTrailCommand(groupId, date(from), date(to), action, requestedBy);
    }

    public static AuditTrailResponse toResponse(AuditTrailResult result) {
        return new AuditTrailResponse(
                result.from(), result.to(), result.truncated(),
                result.entries().stream()
                        .map(entry -> new AuditEntryResponse(
                                entry.id(), entry.at(), entry.actor(), entry.action(), entry.memberId(),
                                entry.memberName(), entry.chargeId(), entry.amount(),
                                YearMonthWebMapper.format(entry.month()), entry.detail()))
                        .toList());
    }

    private static LocalDate date(String text) {
        return text == null || text.isBlank() ? null : LocalDate.parse(text.strip());
    }
}
