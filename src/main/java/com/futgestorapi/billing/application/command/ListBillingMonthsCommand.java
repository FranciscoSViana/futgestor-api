package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

public record ListBillingMonthsCommand(GroupId groupId, String requestedBy) {
}
