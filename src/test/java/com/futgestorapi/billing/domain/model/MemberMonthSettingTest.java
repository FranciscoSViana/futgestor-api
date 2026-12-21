package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberMonthSettingTest {

    private final UUID memberId = UUID.randomUUID();

    @Test
    void standardUsesDefaultTreatmentWithoutOverrides() {
        MemberMonthSetting setting = MemberMonthSetting.standard(memberId);

        assertThat(setting.treatment()).isEqualTo(MonthTreatment.DEFAULT);
        assertThat(setting.dueDay()).isNull();
        assertThat(setting.billableDays()).isNull();
    }

    @Test
    void billableDaysRequireProratedTreatment() {
        assertThatThrownBy(() -> new MemberMonthSetting(memberId, MonthTreatment.FULL, null, 10))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void invalidDueDayIsRejected() {
        assertThatThrownBy(() -> new MemberMonthSetting(memberId, MonthTreatment.DEFAULT, 32, null))
                .isInstanceOf(BusinessRuleException.class);
    }
}
