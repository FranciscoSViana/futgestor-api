package com.futgestorapi.plan.adapter.in.web.dto.response;

import com.futgestorapi.plan.domain.model.MidMonthEntryRule;

public record FeePolicyResponse(boolean goalkeeperExempt, boolean onLeaveCharged, MidMonthEntryRule midMonthEntry) {
}
