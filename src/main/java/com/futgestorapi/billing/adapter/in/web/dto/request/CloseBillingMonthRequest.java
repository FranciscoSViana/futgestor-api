package com.futgestorapi.billing.adapter.in.web.dto.request;

import jakarta.validation.constraints.Size;

public record CloseBillingMonthRequest(@Size(max = 200) String reason) {
}
