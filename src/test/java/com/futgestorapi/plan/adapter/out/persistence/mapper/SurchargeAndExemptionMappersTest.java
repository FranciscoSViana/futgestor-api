package com.futgestorapi.plan.adapter.out.persistence.mapper;

import com.futgestorapi.plan.adapter.out.persistence.entity.SurchargeJpaEntity;
import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SurchargeAndExemptionMappersTest {

    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);

    private final GroupId group = new GroupId(UUID.randomUUID());

    @Test
    void surchargeRoundTripKeepsEverythingIncludingExemptionsAndInactivation() {
        Surcharge surcharge = Surcharge.create(group, "Taxa mensal", Money.of("10"), YearMonth.of(2027, 3), true)
                .adjustAmount(YearMonth.of(2027, 6), Money.of("12"), DEC_2026)
                .exempt(UUID.randomUUID())
                .exempt(UUID.randomUUID())
                .deactivateFrom(YearMonth.of(2027, 12), DEC_2026);

        Surcharge back = SurchargePersistenceMapper.toDomain(SurchargePersistenceMapper.toEntity(surcharge));

        assertThat(back).isEqualTo(surcharge);
    }

    @Test
    void surchargeMonthsAreStoredAsTheFirstDayAndNeverInactivatedStaysNull() {
        Surcharge surcharge = Surcharge.create(group, "Churrasco", Money.of("10"), YearMonth.of(2027, 3), false);

        SurchargeJpaEntity entity = SurchargePersistenceMapper.toEntity(surcharge);

        assertThat(entity.getFirstMonth()).isEqualTo(LocalDate.of(2027, 3, 1));
        assertThat(entity.getInactiveFrom()).isNull();
    }

    @Test
    void exemptionRoundTripKeepsOpenEndAndReason() {
        MemberFeeExemption openEnded =
                MemberFeeExemption.grant(group, UUID.randomUUID(), YearMonth.of(2027, 1), null, "Lesão");
        MemberFeeExemption bounded =
                MemberFeeExemption.grant(group, UUID.randomUUID(), YearMonth.of(2027, 1), YearMonth.of(2027, 5), null);

        assertThat(MemberFeeExemptionPersistenceMapper.toDomain(MemberFeeExemptionPersistenceMapper.toEntity(openEnded)))
                .isEqualTo(openEnded);
        assertThat(MemberFeeExemptionPersistenceMapper.toDomain(MemberFeeExemptionPersistenceMapper.toEntity(bounded)))
                .isEqualTo(bounded);
    }
}
