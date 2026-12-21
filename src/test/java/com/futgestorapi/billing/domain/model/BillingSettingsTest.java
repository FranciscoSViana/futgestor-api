package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BillingSettingsTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());

    @Test
    void defaultsUseDayTen() {
        assertThat(BillingSettings.defaults(GROUP).dueDay()).isEqualTo(10);
    }

    @Test
    void dueDayCanBeChanged() {
        assertThat(BillingSettings.defaults(GROUP).withDueDay(5).dueDay()).isEqualTo(5);
    }

    @Test
    void invalidDueDayIsRejected() {
        assertThatThrownBy(() -> new BillingSettings(GROUP, 0)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> new BillingSettings(GROUP, 32)).isInstanceOf(BusinessRuleException.class);
    }
}
