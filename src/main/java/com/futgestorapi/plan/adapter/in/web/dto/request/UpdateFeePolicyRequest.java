package com.futgestorapi.plan.adapter.in.web.dto.request;

import com.futgestorapi.plan.domain.model.MidMonthEntryRule;
import jakarta.validation.constraints.NotNull;

public record UpdateFeePolicyRequest(
        @NotNull Boolean goalkeeperExempt,
        @NotNull Boolean onLeaveCharged,
        @NotNull MidMonthEntryRule midMonthEntry) {
}
