package com.futgestorapi.billing.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReopenBillingMonthRequest(@NotBlank @Size(min = 5, max = 200) String reason) {
}
