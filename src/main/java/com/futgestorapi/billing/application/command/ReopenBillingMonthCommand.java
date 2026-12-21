package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;

public record ReopenBillingMonthCommand(GroupId groupId, YearMonth month, String reason, String requestedBy) {
}
