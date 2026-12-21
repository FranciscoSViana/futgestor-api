package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.RegenerateMonthChargesCommand;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListMemberMonthSettingsPort;
import com.futgestorapi.billing.application.port.out.LoadBillingSettingsPort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.result.RegenerateMonthChargesResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.plan.application.port.in.GetPlanSnapshotUseCase;
import com.futgestorapi.plan.application.result.PlanSnapshotResult;
import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.BillableMemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class RegenerateMonthChargesServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth JAN = YearMonth.of(2027, 1);
    private static final LocalDate DUE = LocalDate.of(2027, 1, 10);
    private static final LocalDate VETERAN = LocalDate.of(2020, 3, 1);
    private static final String MANAGER = "gestor@web.test";

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final GetPlanSnapshotUseCase getPlanSnapshot = mock(GetPlanSnapshotUseCase.class);
    private final BillableMemberLookup memberLookup = mock(BillableMemberLookup.class);
    private final LoadBillingSettingsPort loadSettings = mock(LoadBillingSettingsPort.class);
    private final ListMemberMonthSettingsPort listMemberSettings = mock(ListMemberMonthSettingsPort.class);
    private final ListChargesPort listCharges = mock(ListChargesPort.class);
    private final SaveChargePort saveCharge = mock(SaveChargePort.class);
    private final MonthClosureGuardService monthGuard = mock(MonthClosureGuardService.class);

    private final MonthChargesPlanningService planning = new MonthChargesPlanningService(getPlanSnapshot, memberLookup, loadSettings, listMemberSettings);
    private final RegenerateMonthChargesService service = new RegenerateMonthChargesService(managerAccess, planning, listCharges, saveCharge, monthGuard);

    private final UUID memberA = UUID.randomUUID();

    @BeforeEach
    void stubDefaults() {
        when(getPlanSnapshot.execute(GROUP)).thenReturn(new PlanSnapshotResult(
                FeePolicy.defaults(GROUP), MonthlyFeePlan.start(GROUP, Money.of("70.00"), JAN), List.of(), List.of()));
        when(memberLookup.findAllOf(GROUP)).thenReturn(
                List.of(new BillableMember(memberA, VETERAN, false, BillableMemberStatus.ACTIVE)));
        when(saveCharge.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static Charge baseCharge(UUID memberId, String fee, String paid, boolean cancelled) {
        return new Charge(ChargeId.newId(), GROUP, memberId, JAN, DUE,
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade 01/2027", null, new BigDecimal(fee))),
                new BigDecimal(paid), cancelled, null);
    }

    private static Charge adjustmentOf(Charge original, String amount) {
        return new Charge(ChargeId.newId(), GROUP, original.memberId(), JAN, DUE,
                List.of(new ChargeLine(ChargeKind.ADJUSTMENT, "Diferença do reajuste", null, new BigDecimal(amount))),
                new BigDecimal("0.00"), false, original.id());
    }

    private void existing(Charge... charges) {
        when(listCharges.findByGroupAndMonth(GROUP, JAN)).thenReturn(List.of(charges));
    }

    private RegenerateMonthChargesResult run(boolean chargeDifference) {
        return service.execute(new RegenerateMonthChargesCommand(GROUP, JAN, chargeDifference, null, MANAGER));
    }

    @Test
    void unpaidChargeIsRecalculatedKeepingItsIdentity() {
        Charge old = baseCharge(memberA, "60.00", "0.00", false);
        existing(old);

        RegenerateMonthChargesResult result = run(false);

        assertThat(result.recalculated()).isEqualTo(1);
        verify(saveCharge).saveAll(argThat(list -> list.size() == 1
                && list.get(0).id().equals(old.id())
                && list.get(0).total().compareTo(new BigDecimal("70.00")) == 0));
    }

    @Test
    void unpaidChargeAlreadyUpToDateIsLeftAlone() {
        existing(baseCharge(memberA, "70.00", "0.00", false));

        RegenerateMonthChargesResult result = run(false);

        assertThat(result.recalculated()).isZero();
        assertThat(result.keptAsIs()).isEqualTo(1);
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void paidChargeGetsAnAdjustmentWhenManagerChoosesToChargeTheDifference() {
        Charge paid = baseCharge(memberA, "60.00", "60.00", false);
        existing(paid);

        RegenerateMonthChargesResult result = run(true);

        assertThat(result.adjustmentsCreated()).isEqualTo(1);
        assertThat(result.totalAdjustments()).isEqualByComparingTo("10.00");
        verify(saveCharge).saveAll(argThat(list -> list.size() == 1
                && paid.id().equals(list.get(0).adjustsChargeId())
                && list.get(0).total().compareTo(new BigDecimal("10.00")) == 0));
    }

    @Test
    void paidChargeIsKeptWhenManagerDoesNotChargeTheDifference() {
        existing(baseCharge(memberA, "60.00", "60.00", false));

        RegenerateMonthChargesResult result = run(false);

        assertThat(result.adjustmentsCreated()).isZero();
        assertThat(result.keptAsIs()).isEqualTo(1);
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void partiallyPaidChargeIsNeverRecalculated() {
        existing(baseCharge(memberA, "60.00", "20.00", false));

        RegenerateMonthChargesResult result = run(false);

        assertThat(result.recalculated()).isZero();
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void existingAdjustmentsAreDiscountedFromTheDifference() {
        Charge paid = baseCharge(memberA, "60.00", "60.00", false);
        existing(paid, adjustmentOf(paid, "10.00"));

        RegenerateMonthChargesResult result = run(true);

        assertThat(result.adjustmentsCreated()).isZero();
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void decreaseIsNotRefunded() {
        existing(baseCharge(memberA, "80.00", "80.00", false));

        RegenerateMonthChargesResult result = run(true);

        assertThat(result.adjustmentsCreated()).isZero();
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void chargeWithoutCurrentCalculationIsKeptNotCancelled() {
        when(listMemberSettings.findByGroupAndMonth(GROUP, JAN))
                .thenReturn(List.of(new MemberMonthSetting(memberA, MonthTreatment.EXEMPT, null, null)));
        existing(baseCharge(memberA, "60.00", "0.00", false));

        RegenerateMonthChargesResult result = run(true);

        assertThat(result.keptAsIs()).isEqualTo(1);
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void cancelledChargesAreIgnored() {
        existing(baseCharge(memberA, "60.00", "0.00", true));

        RegenerateMonthChargesResult result = run(true);

        assertThat(result.recalculated()).isZero();
        assertThat(result.keptAsIs()).isZero();
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void nonManagerCannotRegenerate() {
        doThrow(new IllegalStateException("não é gestor")).when(managerAccess).requireManager(MANAGER, GROUP);

        assertThatThrownBy(() -> run(true)).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(saveCharge, listCharges);
    }
}
