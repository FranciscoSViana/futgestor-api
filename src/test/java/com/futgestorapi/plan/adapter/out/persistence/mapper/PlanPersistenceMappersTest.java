package com.futgestorapi.plan.adapter.out.persistence.mapper;

import com.futgestorapi.plan.adapter.out.persistence.entity.MonthlyFeePlanJpaEntity;
import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.plan.domain.model.MidMonthEntryRule;
import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlanPersistenceMappersTest {

    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);

    private final GroupId group = new GroupId(UUID.randomUUID());

    @Test
    void feePolicyRoundTripKeepsEverything() {
        FeePolicy policy = FeePolicy.defaults(group)
                .withGoalkeeperExempt(false)
                .withOnLeaveCharged(true)
                .withMidMonthEntry(MidMonthEntryRule.FULL);

        FeePolicy back = FeePolicyPersistenceMapper.toDomain(FeePolicyPersistenceMapper.toEntity(policy));

        assertThat(back).isEqualTo(policy);
    }

    @Test
    void monthlyFeePlanRoundTripKeepsEverything() {
        MonthlyFeePlan plan = MonthlyFeePlan.start(group, Money.of("70"), YearMonth.of(2026, 9))
                .adjust(YearMonth.of(2027, 1), Money.of("75"), DEC_2026);

        MonthlyFeePlan back =
                MonthlyFeePlanPersistenceMapper.toDomain(MonthlyFeePlanPersistenceMapper.toEntity(plan));

        assertThat(back).isEqualTo(plan);
    }

    @Test
    void feeMonthsAreStoredAsTheFirstDay() {
        MonthlyFeePlan plan = MonthlyFeePlan.start(group, Money.of("70"), YearMonth.of(2026, 9));

        MonthlyFeePlanJpaEntity entity = MonthlyFeePlanPersistenceMapper.toEntity(plan);

        assertThat(entity.getPrices())
                .extracting(price -> price.getEffectiveFrom())
                .containsExactly(LocalDate.of(2026, 9, 1));
    }
}
