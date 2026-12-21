package com.futgestorapi.billing.application.result;

import java.time.YearMonth;

public record GenerateMonthForAllGroupsResult(YearMonth month, int groups, int failedGroups, int chargesCreated) {
}
