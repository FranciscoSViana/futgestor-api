package com.futgestorapi.billing.adapter.in.web.mapper;

import com.futgestorapi.billing.application.command.ExportMemberStatementCommand;
import com.futgestorapi.billing.application.command.ExportMonthChargesCommand;
import com.futgestorapi.billing.domain.model.ExportFormat;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.UUID;

public final class ExportWebMapper {

    private ExportWebMapper() {
    }

    public static ExportMemberStatementCommand toStatementCommand(
            GroupId groupId, UUID memberId, String format, String requestedBy) {
        return new ExportMemberStatementCommand(groupId, memberId, ExportFormat.parse(format), requestedBy);
    }

    public static ExportMonthChargesCommand toMonthCommand(
            GroupId groupId, String month, String format, String requestedBy) {
        return new ExportMonthChargesCommand(groupId, YearMonth.parse(month), ExportFormat.parse(format), requestedBy);
    }
}
