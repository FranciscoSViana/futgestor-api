package com.futgestorapi.billing.application.command;

import java.time.YearMonth;
import java.util.Objects;

public record GenerateMonthForAllGroupsCommand(YearMonth month) {

    public GenerateMonthForAllGroupsCommand {
        Objects.requireNonNull(month, "month");
    }
}
