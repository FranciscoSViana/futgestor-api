package com.futgestorapi.billing.adapter.in.web.dto.response;

public record GenerateMonthForAllGroupsResponse(String month, int groups, int failedGroups, int chargesCreated) {
}
