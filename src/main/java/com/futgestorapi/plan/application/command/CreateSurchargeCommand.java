package com.futgestorapi.plan.application.command;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;

import java.time.YearMonth;

/**
 * {@code firstMonth} nulo = mês atual.
 */
public record CreateSurchargeCommand(
        GroupId groupId, String name, Money amount, YearMonth firstMonth, boolean recurring, String requestedBy) {
}
