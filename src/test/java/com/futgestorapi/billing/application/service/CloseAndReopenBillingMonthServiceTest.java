package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.CloseBillingMonthCommand;
import com.futgestorapi.billing.application.command.ReopenBillingMonthCommand;
import com.futgestorapi.billing.application.port.out.LoadMonthClosurePort;
import com.futgestorapi.billing.application.port.out.SaveMonthClosurePort;
import com.futgestorapi.billing.application.result.BillingMonthResult;
import com.futgestorapi.billing.domain.model.MonthClosure;
import com.futgestorapi.billing.domain.model.MonthClosureAction;
import com.futgestorapi.billing.domain.model.MonthClosureEvent;
import com.futgestorapi.billing.domain.model.MonthClosureStatus;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CloseAndReopenBillingMonthServiceTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final YearMonth month = YearMonth.of(2026, 12);
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadMonthClosurePort load = mock(LoadMonthClosurePort.class);
    private final SaveMonthClosurePort save = mock(SaveMonthClosurePort.class);
    private final CloseBillingMonthService close = new CloseBillingMonthService(managerAccess, load, save);
    private final ReopenBillingMonthService reopen = new ReopenBillingMonthService(managerAccess, load, save);

    private static void assertCode(Throwable thrown, String code) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessRuleException.class,
                exception -> assertThat(exception.code()).isEqualTo(code));
    }

    private MonthClosure closedMonth() {
        return MonthClosure.close(group, month, null, MANAGER, Instant.now());
    }

    @Test
    void closingSavesTheStateAndTheEventTogether() {
        when(load.find(group, month)).thenReturn(Optional.empty());

        BillingMonthResult result = close.execute(new CloseBillingMonthCommand(group, month, "fim do mês", MANAGER));

        assertThat(result.status()).isEqualTo(MonthClosureStatus.CLOSED);
        ArgumentCaptor<MonthClosure> state = ArgumentCaptor.forClass(MonthClosure.class);
        ArgumentCaptor<MonthClosureEvent> event = ArgumentCaptor.forClass(MonthClosureEvent.class);
        verify(save).save(state.capture(), event.capture());
        assertThat(state.getValue().isClosed()).isTrue();
        assertThat(event.getValue().action()).isEqualTo(MonthClosureAction.CLOSE);
        assertThat(event.getValue().reason()).isEqualTo("fim do mês");
        assertThat(event.getValue().performedBy()).isEqualTo(MANAGER);
    }

    @Test
    void closingAnAlreadyClosedMonthIsRejected() {
        when(load.find(group, month)).thenReturn(Optional.of(closedMonth()));

        assertThatThrownBy(() -> close.execute(new CloseBillingMonthCommand(group, month, null, MANAGER)))
                .satisfies(thrown -> assertCode(thrown, "MONTH_ALREADY_CLOSED"));
        verifyNoInteractions(save);
    }

    @Test
    void aReopenedMonthCanBeClosedAgain() {
        when(load.find(group, month)).thenReturn(Optional.of(closedMonth().reopen("correção", MANAGER, Instant.now())));

        BillingMonthResult result = close.execute(new CloseBillingMonthCommand(group, month, null, MANAGER));

        assertThat(result.status()).isEqualTo(MonthClosureStatus.CLOSED);
    }

    @Test
    void reopeningSavesAnOpenStateAndAReopenEventWithTheReason() {
        when(load.find(group, month)).thenReturn(Optional.of(closedMonth()));

        BillingMonthResult result = reopen.execute(
                new ReopenBillingMonthCommand(group, month, "corrigir valor da mensalidade", MANAGER));

        assertThat(result.status()).isEqualTo(MonthClosureStatus.OPEN);
        ArgumentCaptor<MonthClosureEvent> event = ArgumentCaptor.forClass(MonthClosureEvent.class);
        verify(save).save(any(MonthClosure.class), event.capture());
        assertThat(event.getValue().action()).isEqualTo(MonthClosureAction.REOPEN);
        assertThat(event.getValue().reason()).isEqualTo("corrigir valor da mensalidade");
    }

    @Test
    void reopeningWithoutReasonOrOutsideAClosedMonthIsRejected() {
        when(load.find(group, month)).thenReturn(Optional.of(closedMonth()));
        assertThatThrownBy(() -> reopen.execute(new ReopenBillingMonthCommand(group, month, " ", MANAGER)))
                .satisfies(thrown -> assertCode(thrown, "MONTH_REOPEN_REASON_REQUIRED"));

        when(load.find(group, month)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> reopen.execute(new ReopenBillingMonthCommand(group, month, "motivo válido", MANAGER)))
                .satisfies(thrown -> assertCode(thrown, "MONTH_NOT_CLOSED"));
        verifyNoInteractions(save);
    }

    @Test
    void nonManagerIsBlockedBeforeAnythingIsRead() {
        doThrow(new IllegalStateException("sem acesso")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> close.execute(new CloseBillingMonthCommand(group, month, null, "intruso")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> reopen.execute(new ReopenBillingMonthCommand(group, month, "motivo válido", "intruso")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(load, save);
    }
}
