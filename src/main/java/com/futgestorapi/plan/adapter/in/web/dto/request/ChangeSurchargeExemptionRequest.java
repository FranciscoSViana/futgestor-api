package com.futgestorapi.plan.adapter.in.web.dto.request;

import com.futgestorapi.plan.domain.model.SurchargeExemptionAction;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ChangeSurchargeExemptionRequest(
        @NotNull UUID memberId, @NotNull SurchargeExemptionAction action) {
}
