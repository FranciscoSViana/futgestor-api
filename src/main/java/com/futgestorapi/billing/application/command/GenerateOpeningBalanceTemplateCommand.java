package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

public record GenerateOpeningBalanceTemplateCommand(GroupId groupId, String requestedBy) {
}
