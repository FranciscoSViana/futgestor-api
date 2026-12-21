package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.port.out.LoadMonthClosurePort;
import com.futgestorapi.billing.domain.model.MonthClosure;
import com.futgestorapi.billing.domain.model.MonthClosureStatus;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MonthClosureGuardServiceTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final YearMonth month = YearMonth.of(2026, 12);
    private final LoadMonthClosurePort load = mock(LoadMonthClosurePort.class);
    private final MonthClosureGuardService guard = new MonthClosureGuardService(load);

    @Test
    void aMonthWithoutRecordIsOpen() {
        when(load.find(group, month)).thenReturn(Optional.empty());

        assertThat(guard.isClosed(group, month)).isFalse();
        assertThatCode(() -> guard.requireOpen(group, month)).doesNotThrowAnyException();
    }

    @Test
    void aReopenedMonthIsOpen() {
        when(load.find(group, month)).thenReturn(Optional.of(
                new MonthClosure(group, month, MonthClosureStatus.OPEN, Instant.now(), "gestor", "motivo ok")));

        assertThat(guard.isClosed(group, month)).isFalse();
        assertThatCode(() -> guard.requireOpen(group, month)).doesNotThrowAnyException();
    }

    @Test
    void aClosedMonthBlocks() {
        when(load.find(group, month)).thenReturn(Optional.of(
                MonthClosure.close(group, month, null, "gestor", Instant.now())));

        assertThat(guard.isClosed(group, month)).isTrue();
        assertThatThrownBy(() -> guard.requireOpen(group, month))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        exception -> assertThat(exception.code()).isEqualTo("MONTH_CLOSED"));
    }
}
