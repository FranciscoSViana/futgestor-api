package com.futgestorapi.plan.application.result;

import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.plan.domain.model.MidMonthEntryRule;

public record FeePolicyResult(boolean goalkeeperExempt, boolean onLeaveCharged, MidMonthEntryRule midMonthEntry) {

    public static FeePolicyResult from(FeePolicy policy) {
        return new FeePolicyResult(policy.goalkeeperExempt(), policy.onLeaveCharged(), policy.midMonthEntry());
    }
}
