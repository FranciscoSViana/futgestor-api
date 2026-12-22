package com.futgestorapi.billing.adapter.in.web.mapper;

import com.futgestorapi.billing.adapter.in.web.dto.request.UpdateNotificationSettingsRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.CollectionMessageResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.CollectionMessagesResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.NotificationSettingsResponse;
import com.futgestorapi.billing.application.command.BuildCollectionMessagesCommand;
import com.futgestorapi.billing.application.command.UpdateNotificationSettingsCommand;
import com.futgestorapi.billing.application.result.CollectionMessagesResult;
import com.futgestorapi.billing.application.result.NotificationSettingsResult;
import com.futgestorapi.billing.domain.model.NotificationScope;
import com.futgestorapi.billing.domain.model.ReminderOffsets;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;
import java.util.List;

public final class BillingNotificationWebMapper {

    private BillingNotificationWebMapper() {
    }

    public static UpdateNotificationSettingsCommand toUpdateCommand(
            GroupId groupId, UpdateNotificationSettingsRequest request, String requestedBy) {
        return new UpdateNotificationSettingsCommand(
                groupId, request.groupMessageEnabled(), request.individualMessageEnabled(), request.emailEnabled(),
                request.smsEnabled(), request.reminderOffsets(), request.groupTemplate(),
                request.individualTemplate(), requestedBy);
    }

    /**
     * Data inválida vira DateTimeParseException (400); escopo e dias inválidos viram erro de regra (422).
     */
    public static BuildCollectionMessagesCommand toMessagesCommand(
            GroupId groupId, String scope, String asOf, String offsets, boolean allOverdue, String requestedBy) {
        LocalDate date = asOf == null || asOf.isBlank() ? null : LocalDate.parse(asOf.strip());
        List<Integer> days = offsets == null || offsets.isBlank() ? null : ReminderOffsets.parse(offsets).values();
        return new BuildCollectionMessagesCommand(
                groupId, NotificationScope.parse(scope), date, days, allOverdue, requestedBy);
    }

    public static NotificationSettingsResponse toResponse(NotificationSettingsResult result) {
        return new NotificationSettingsResponse(
                result.groupMessageEnabled(), result.individualMessageEnabled(), result.emailEnabled(),
                result.smsEnabled(), result.reminderOffsets(), result.groupTemplate(), result.individualTemplate(),
                result.customized(), result.updatedAt(), result.updatedBy());
    }

    public static CollectionMessagesResponse toResponse(CollectionMessagesResult result) {
        return new CollectionMessagesResponse(
                result.asOf(), result.offsets(), result.allOverdue(), result.memberCount(),
                result.totalOutstanding(), result.groupMessage(),
                result.individualMessages().stream()
                        .map(message -> new CollectionMessageResponse(
                                message.memberId(), message.memberName(), message.outstanding(), message.text()))
                        .toList());
    }
}
