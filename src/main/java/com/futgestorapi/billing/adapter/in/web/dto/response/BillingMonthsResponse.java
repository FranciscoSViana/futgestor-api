package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.util.List;

public record BillingMonthsResponse(List<BillingMonthResponse> months, List<BillingMonthEventResponse> history) {
}
