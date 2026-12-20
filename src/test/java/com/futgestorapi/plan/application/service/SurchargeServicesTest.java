package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.AdjustSurchargeAmountCommand;
import com.futgestorapi.plan.application.command.ChangeSurchargeExemptionCommand;
import com.futgestorapi.plan.application.command.CreateSurchargeCommand;
import com.futgestorapi.plan.application.command.DeactivateSurchargeCommand;
import com.futgestorapi.plan.application.port.out.ListSurchargesPort;
import com.futgestorapi.plan.application.port.out.LoadSurchargePort;
import com.futgestorapi.plan.application.port.out.SaveSurchargePort;
import com.futgestorapi.plan.application.result.SurchargeResult;
import com.futgestorapi.plan.domain.exception.SurchargeNotFoundException;
import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.plan.domain.model.SurchargeExemptionAction;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SurchargeServicesTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);
    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);
    private static final YearMonth MAR_2027 = YearMonth.of(2027, 3);
    private static final String MANAGER = "gestor@it.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final Surcharge oneOff = Surcharge.create(group, "Churrasco", Money.of("10"), MAR_2027, false);
    private final Surcharge recurring = Surcharge.create(group, "Taxa mensal", Money.of("10"), MAR_2027, true);

    @Mock
    private ManagerAccess managerAccess;

    @Mock
    private LoadSurchargePort loadPort;

    @Mock
    private SaveSurchargePort savePort;

    @Mock
    private ListSurchargesPort listPort;

    private CreateSurchargeService createService;
    private AdjustSurchargeAmountService adjustService;
    private DeactivateSurchargeService deactivateService;
    private ChangeSurchargeExemptionService exemptionService;

    @BeforeEach
    void setUp() {
        createService = new CreateSurchargeService(managerAccess, savePort, CLOCK);
        adjustService = new AdjustSurchargeAmountService(managerAccess, loadPort, savePort, CLOCK);
        deactivateService = new DeactivateSurchargeService(managerAccess, loadPort, savePort, CLOCK);
        exemptionService = new ChangeSurchargeExemptionService(managerAccess, loadPort, savePort, CLOCK);
    }

    private void saveReturnsItsArgument() {
        when(savePort.save(any(Surcharge.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createDefaultsTheFirstMonthToTheCurrentOne() {
        saveReturnsItsArgument();

        SurchargeResult result = createService.execute(
                new CreateSurchargeCommand(group, " Churrasco ", Money.of("10"), null, false, MANAGER));

        assertThat(result.name()).isEqualTo("Churrasco");
        assertThat(result.firstMonth()).isEqualTo(DEC_2026);
        assertThat(result.recurring()).isFalse();
        assertThat(result.deactivated()).isFalse();
        assertThat(result.currentAmount()).isEqualByComparingTo("10.00");
    }

    @Test
    void nonManagerCannotCreate() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> createService.execute(
                new CreateSurchargeCommand(group, "Churrasco", Money.of("10"), null, false, "comum@it.test")))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(savePort);
    }

    @Test
    void adjustmentInDecemberRepricesAOneOffScheduledForLater() {
        when(loadPort.findByIdAndGroup(oneOff.id(), group)).thenReturn(Optional.of(oneOff));
        saveReturnsItsArgument();

        SurchargeResult result = adjustService.execute(
                new AdjustSurchargeAmountCommand(group, oneOff.id(), null, Money.of("15"), MANAGER));

        assertThat(result.currentAmount()).isEqualByComparingTo("15.00");
        assertThat(result.amountHistory()).hasSize(1);
        assertThat(result.amountHistory().get(0).effectiveFrom()).isEqualTo(DEC_2026);
    }

    @Test
    void adjustOfUnknownSurchargeIsNotFound() {
        when(loadPort.findByIdAndGroup(oneOff.id(), group)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adjustService.execute(
                new AdjustSurchargeAmountCommand(group, oneOff.id(), null, Money.of("15"), MANAGER)))
                .isInstanceOf(SurchargeNotFoundException.class);
    }

    @Test
    void deactivationRecordsTheFirstMonthWithoutCharge() {
        when(loadPort.findByIdAndGroup(recurring.id(), group)).thenReturn(Optional.of(recurring));
        saveReturnsItsArgument();

        SurchargeResult result = deactivateService.execute(
                new DeactivateSurchargeCommand(group, recurring.id(), YearMonth.of(2027, 7), MANAGER));

        assertThat(result.deactivated()).isTrue();
        assertThat(result.inactiveFrom()).isEqualTo(YearMonth.of(2027, 7));
    }

    @Test
    void exemptsAMember() {
        when(loadPort.findByIdAndGroup(oneOff.id(), group)).thenReturn(Optional.of(oneOff));
        saveReturnsItsArgument();

        SurchargeResult result = exemptionService.execute(new ChangeSurchargeExemptionCommand(
                group, oneOff.id(), ana, SurchargeExemptionAction.EXEMPT, MANAGER));

        assertThat(result.exemptMembers()).containsExactly(ana);
    }

    @Test
    void removesAnExemption() {
        Surcharge exempted = oneOff.exempt(ana);
        when(loadPort.findByIdAndGroup(exempted.id(), group)).thenReturn(Optional.of(exempted));
        saveReturnsItsArgument();

        SurchargeResult result = exemptionService.execute(new ChangeSurchargeExemptionCommand(
                group, exempted.id(), ana, SurchargeExemptionAction.REMOVE, MANAGER));

        assertThat(result.exemptMembers()).isEmpty();
    }

    @Test
    void getAndListReturnTheSurcharges() {
        when(loadPort.findByIdAndGroup(oneOff.id(), group)).thenReturn(Optional.of(oneOff));
        when(listPort.findByGroup(group)).thenReturn(List.of(oneOff, recurring));

        SurchargeResult one = new GetSurchargeService(loadPort, CLOCK).execute(group, oneOff.id());
        List<SurchargeResult> all = new ListSurchargesService(listPort, CLOCK).execute(group);

        assertThat(one.name()).isEqualTo("Churrasco");
        assertThat(one.currentAmount()).isNull();
        assertThat(all).extracting(SurchargeResult::name).containsExactly("Churrasco", "Taxa mensal");
    }
}
