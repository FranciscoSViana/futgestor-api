package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.SetMonthlyFeeCommand;
import com.futgestorapi.plan.application.port.out.LoadMonthlyFeePlanPort;
import com.futgestorapi.plan.application.port.out.SaveMonthlyFeePlanPort;
import com.futgestorapi.plan.application.result.MonthlyFeeResult;
import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MonthlyFeeServicesTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);
    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);
    private static final YearMonth JAN_2027 = YearMonth.of(2027, 1);

    private final GroupId group = new GroupId(UUID.randomUUID());

    @Mock
    private ManagerAccess managerAccess;

    @Mock
    private LoadMonthlyFeePlanPort loadPort;

    @Mock
    private SaveMonthlyFeePlanPort savePort;

    private SetMonthlyFeeService setService;

    @BeforeEach
    void setUp() {
        setService = new SetMonthlyFeeService(managerAccess, loadPort, savePort, CLOCK);
    }

    @Test
    void firstFeeCreatesThePlanAndIsNotCurrentUntilItsMonth() {
        when(loadPort.findByGroup(group)).thenReturn(Optional.empty());
        when(savePort.save(any(MonthlyFeePlan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MonthlyFeeResult result =
                setService.execute(new SetMonthlyFeeCommand(group, JAN_2027, Money.of("70"), "gestor@it.test"));

        assertThat(result.currentFee()).isNull();
        assertThat(result.history()).hasSize(1);
        assertThat(result.history().get(0).effectiveFrom()).isEqualTo(JAN_2027);
        assertThat(result.history().get(0).amount()).isEqualByComparingTo("70.00");
    }

    @Test
    void missingStartDefaultsToTheCurrentMonth() {
        when(loadPort.findByGroup(group)).thenReturn(Optional.empty());
        when(savePort.save(any(MonthlyFeePlan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MonthlyFeeResult result =
                setService.execute(new SetMonthlyFeeCommand(group, null, Money.of("70"), "gestor@it.test"));

        assertThat(result.history().get(0).effectiveFrom()).isEqualTo(DEC_2026);
        assertThat(result.currentFee()).isEqualByComparingTo("70.00");
    }

    @Test
    void adjustmentInDecemberRepricesTheMonthsGeneratedForTheFuture() {
        when(loadPort.findByGroup(group))
                .thenReturn(Optional.of(MonthlyFeePlan.start(group, Money.of("70"), JAN_2027)));
        when(savePort.save(any(MonthlyFeePlan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MonthlyFeeResult result =
                setService.execute(new SetMonthlyFeeCommand(group, DEC_2026, Money.of("75"), "gestor@it.test"));

        assertThat(result.currentFee()).isEqualByComparingTo("75.00");
        assertThat(result.history()).hasSize(1);
        assertThat(result.history().get(0).effectiveFrom()).isEqualTo(DEC_2026);
    }

    @Test
    void nonManagerCannotSetTheFee() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> setService.execute(
                new SetMonthlyFeeCommand(group, JAN_2027, Money.of("70"), "comum@it.test")))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(loadPort, savePort);
    }

    @Test
    void getWithoutPlanIsEmpty() {
        when(loadPort.findByGroup(group)).thenReturn(Optional.empty());

        MonthlyFeeResult result = new GetMonthlyFeeService(loadPort, CLOCK).execute(group);

        assertThat(result.currentFee()).isNull();
        assertThat(result.history()).isEmpty();
    }

    @Test
    void getWithPlanReturnsTheCurrentFeeAndTheHistory() {
        when(loadPort.findByGroup(group))
                .thenReturn(Optional.of(MonthlyFeePlan.start(group, Money.of("70"), YearMonth.of(2026, 9))));

        MonthlyFeeResult result = new GetMonthlyFeeService(loadPort, CLOCK).execute(group);

        assertThat(result.currentFee()).isEqualByComparingTo("70.00");
        assertThat(result.history()).hasSize(1);
    }
}
