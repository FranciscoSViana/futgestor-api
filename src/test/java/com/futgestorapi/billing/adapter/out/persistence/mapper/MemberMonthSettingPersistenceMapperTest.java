package com.futgestorapi.billing.adapter.out.persistence.mapper;

import com.futgestorapi.billing.adapter.out.persistence.entity.MemberMonthSettingJpaEntity;
import com.futgestorapi.billing.domain.model.MemberMonthSetting;
import com.futgestorapi.billing.domain.model.MonthTreatment;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MemberMonthSettingPersistenceMapperTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth JAN = YearMonth.of(2027, 1);

    private final MemberMonthSettingPersistenceMapper mapper = new MemberMonthSettingPersistenceMapper();

    @Test
    void roundTripPreservesAllFields() {
        MemberMonthSetting setting = new MemberMonthSetting(UUID.randomUUID(), MonthTreatment.PRORATED, 20, 10);

        MemberMonthSettingJpaEntity entity = mapper.toEntity(UUID.randomUUID(), GROUP, JAN, setting);

        assertThat(entity.getReferenceMonth()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(mapper.toDomain(entity)).isEqualTo(setting);
    }

    @Test
    void standardSettingKeepsNullOverrides() {
        MemberMonthSetting setting = MemberMonthSetting.standard(UUID.randomUUID());

        MemberMonthSetting restored = mapper.toDomain(mapper.toEntity(UUID.randomUUID(), GROUP, JAN, setting));

        assertThat(restored.treatment()).isEqualTo(MonthTreatment.DEFAULT);
        assertThat(restored.dueDay()).isNull();
        assertThat(restored.billableDays()).isNull();
    }
}
