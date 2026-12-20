package com.futgestorapi.plan.application.command;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;

import java.time.YearMonth;

/**
 * Define a primeira mensalidade ou reajusta a existente. {@code effectiveFrom} nulo = mês atual.
 */
public record SetMonthlyFeeCommand(GroupId groupId, YearMonth effectiveFrom, Money amount, String requestedBy) {
}
