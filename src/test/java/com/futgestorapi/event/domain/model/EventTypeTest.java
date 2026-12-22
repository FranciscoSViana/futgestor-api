package com.futgestorapi.event.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventTypeTest {

    @Test
    void parsesIgnoringCaseAndSpaces() {
        assertThat(EventType.parse("barbecue")).isEqualTo(EventType.BARBECUE);
        assertThat(EventType.parse(" Match ")).isEqualTo(EventType.MATCH);
    }

    @Test
    void unknownOrMissingTypeIsABusinessRuleError() {
        assertThatThrownBy(() -> EventType.parse("festa"))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_TYPE_INVALID"));
        assertThatThrownBy(() -> EventType.parse(null)).isInstanceOf(BusinessRuleException.class);
    }
}
