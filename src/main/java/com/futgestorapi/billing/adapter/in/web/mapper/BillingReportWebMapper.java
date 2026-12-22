package com.futgestorapi.billing.adapter.in.web.mapper;

import com.futgestorapi.billing.adapter.in.web.dto.response.CollectionMonthResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.CollectionReportResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.DelinquencyReportResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.DelinquentMemberResponse;
import com.futgestorapi.billing.application.command.GetCollectionReportCommand;
import com.futgestorapi.billing.application.command.GetDelinquencyReportCommand;
import com.futgestorapi.billing.application.result.CollectionReportResult;
import com.futgestorapi.billing.application.result.DelinquencyReportResult;
import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;

public final class BillingReportWebMapper {

    private BillingReportWebMapper() {
    }

    /**
     * Data inválida vira DateTimeParseException, que o tratador global responde com 400.
     */
    public static GetDelinquencyReportCommand toDelinquencyCommand(GroupId groupId, String asOf, String requestedBy) {
        LocalDate date = asOf == null || asOf.isBlank() ? null : LocalDate.parse(asOf.strip());
        return new GetDelinquencyReportCommand(groupId, date, requestedBy);
    }

    public static GetCollectionReportCommand toCollectionCommand(
            GroupId groupId, String from, String to, String requestedBy) {
        return new GetCollectionReportCommand(
                groupId, YearMonthWebMapper.parse(from), YearMonthWebMapper.parse(to), requestedBy);
    }

    public static DelinquencyReportResponse toResponse(DelinquencyReportResult result) {
        return new DelinquencyReportResponse(
                result.asOf(), result.totalOutstanding(),
                result.members().stream()
                        .map(member -> new DelinquentMemberResponse(
                                member.memberId(), member.memberName(), member.overdueCharges(),
                                member.outstanding(), member.oldestDueDate(), member.daysLate()))
                        .toList());
    }

    public static CollectionReportResponse toResponse(CollectionReportResult result) {
        return new CollectionReportResponse(
                YearMonthWebMapper.format(result.from()), YearMonthWebMapper.format(result.to()),
                result.billed(), result.paid(), result.outstanding(),
                result.months().stream()
                        .map(month -> new CollectionMonthResponse(
                                YearMonthWebMapper.format(month.month()), month.billed(), month.paid(),
                                month.outstanding(), month.chargeCount(), month.cancelledCount(),
                                month.billedByKind(), month.countByStatus()))
                        .toList());
    }
}
