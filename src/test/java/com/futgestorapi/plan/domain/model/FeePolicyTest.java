package com.futgestorapi.plan.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FeePolicyTest {

    private final FeePolicy defaults = FeePolicy.defaults(new GroupId(UUID.randomUUID()));

    @Test
    void defaultsMatchTheGroupsAgreement() {
        assertThat(defaults.goalkeeperExempt()).isTrue();
        assertThat(defaults.onLeaveCharged()).isFalse();
        assertThat(defaults.midMonthEntry()).isEqualTo(MidMonthEntryRule.PRORATED);
    }

    @Test
    void withDefaultsOnlyActiveOutfieldPlayersPayTheMonthlyFee() {
        assertThat(defaults.monthlyFeeApplies(false, false)).isTrue();
        assertThat(defaults.monthlyFeeApplies(true, false)).isFalse();
        assertThat(defaults.monthlyFeeApplies(false, true)).isFalse();
        assertThat(defaults.monthlyFeeApplies(true, true)).isFalse();
    }

    @Test
    void groupCanMakeGoalkeepersPay() {
        FeePolicy policy = defaults.withGoalkeeperExempt(false);

        assertThat(policy.monthlyFeeApplies(true, false)).isTrue();
    }

    @Test
    void groupCanChargeMembersOnLeave() {
        FeePolicy policy = defaults.withOnLeaveCharged(true);

        assertThat(policy.monthlyFeeApplies(false, true)).isTrue();
        assertThat(policy.withMidMonthEntry(MidMonthEntryRule.FULL).midMonthEntry())
                .isEqualTo(MidMonthEntryRule.FULL);
        assertThat(policy.withMidMonthEntry(MidMonthEntryRule.FULL).onLeaveCharged()).isTrue();
    }
}
