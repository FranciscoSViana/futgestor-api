package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GenerateMonthChargesCommand;
import com.futgestorapi.billing.application.port.out.*;
import com.futgestorapi.billing.application.result.GenerateMonthChargesResult;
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
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class GenerateMonthChargesServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth JAN = YearMonth.of(2027, 1);
    private static final LocalDate VETERAN = LocalDate.of(2020, 3, 1);
    private static final String MANAGER = "gestor@web.test";

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final GetPlanSnapshotUseCase getPlanSnapshot = mock(GetPlanSnapshotUseCase.class);
    private final BillableMemberLookup memberLookup = mock(BillableMemberLookup.class);
    private final LoadBillingSettingsPort loadSettings = mock(LoadBillingSettingsPort.class);
    private final ListMemberMonthSettingsPort listMemberSettings = mock(ListMemberMonthSettingsPort.class);
    private final ListChargesPort listCharges = mock(ListChargesPort.class);
    private final SaveChargePort saveCharge = mock(SaveChargePort.class);
    private final ListLedgerEntriesPort listLedgerEntries = mock(ListLedgerEntriesPort.class);
    private final SaveLedgerEntryPort saveLedgerEntry = mock(SaveLedgerEntryPort.class);
    private final MonthClosureGuardService monthGuard = mock(MonthClosureGuardService.class);

    private final MonthChargesPlanningService planning = new MonthChargesPlanningService(getPlanSnapshot, memberLookup, loadSettings, listMemberSettings);

    private final MonthChargesIssuingService issuing = new MonthChargesIssuingService(planning, listCharges, saveCharge, listLedgerEntries, saveLedgerEntry, monthGuard);

    private final GenerateMonthChargesService service = new GenerateMonthChargesService(managerAccess, issuing);

    private final UUID memberA = UUID.randomUUID();
    private final UUID memberB = UUID.randomUUID();

    @BeforeEach
    void stubDefaults() {
        when(getPlanSnapshot.execute(GROUP)).thenReturn(new PlanSnapshotResult(
                FeePolicy.defaults(GROUP), MonthlyFeePlan.start(GROUP, Money.of("70.00"), JAN), List.of(), List.of()));
        when(saveCharge.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void withMembers(UUID... ids) {
        List<BillableMember> members = java.util.Arrays.stream(ids)
                .map(id -> new BillableMember(id, VETERAN, false, BillableMemberStatus.ACTIVE))
                .toList();
        when(memberLookup.findAllOf(GROUP)).thenReturn(members);
    }

    private static Charge existingCharge(UUID memberId, ChargeKind kind, ChargeId adjusts) {
        return new Charge(ChargeId.newId(), GROUP, memberId, JAN, LocalDate.of(2027, 1, 10),
                List.of(new ChargeLine(kind, "Linha existente", null, new BigDecimal("70.00"))),
                new BigDecimal("0.00"), false, adjusts);
    }

    private GenerateMonthChargesResult run() {
        return service.execute(new GenerateMonthChargesCommand(GROUP, JAN, MANAGER));
    }

    @Test
    void generatesOneChargePerBillableMember() {
        withMembers(memberA, memberB);

        GenerateMonthChargesResult result = run();

        assertThat(result.created()).isEqualTo(2);
        assertThat(result.alreadyIssued()).isZero();
        assertThat(result.totalCreated()).isEqualByComparingTo("140.00");
        verify(saveCharge).saveAll(argThat(list -> list.size() == 2));
    }

    @Test
    void skipsMembersThatAlreadyHaveTheBaseCharge() {
        withMembers(memberA, memberB);
        when(listCharges.findByGroupAndMonth(GROUP, JAN))
                .thenReturn(List.of(existingCharge(memberA, ChargeKind.MONTHLY_FEE, null)));

        GenerateMonthChargesResult result = run();

        assertThat(result.created()).isEqualTo(1);
        assertThat(result.alreadyIssued()).isEqualTo(1);
        verify(saveCharge).saveAll(argThat(list -> list.size() == 1 && list.get(0).memberId().equals(memberB)));
    }

    @Test
    void adjustmentChargeDoesNotCountAsBaseCharge() {
        withMembers(memberA);
        when(listCharges.findByGroupAndMonth(GROUP, JAN))
                .thenReturn(List.of(existingCharge(memberA, ChargeKind.ADJUSTMENT, ChargeId.newId())));

        GenerateMonthChargesResult result = run();

        assertThat(result.created()).isEqualTo(1);
    }

    @Test
    void savesNothingWhenEveryoneAlreadyHasACharge() {
        withMembers(memberA);
        when(listCharges.findByGroupAndMonth(GROUP, JAN))
                .thenReturn(List.of(existingCharge(memberA, ChargeKind.MONTHLY_FEE, null)));

        GenerateMonthChargesResult result = run();

        assertThat(result.created()).isZero();
        assertThat(result.totalCreated()).isEqualByComparingTo("0.00");
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void usesDefaultDueDayWhenGroupHasNoSettings() {
        withMembers(memberA);
        when(loadSettings.findByGroup(GROUP)).thenReturn(Optional.empty());

        run();

        verify(saveCharge).saveAll(argThat(list -> list.get(0).dueDate().equals(LocalDate.of(2027, 1, 10))));
    }

    @Test
    void usesTheGroupConfiguredDueDay() {
        withMembers(memberA);
        when(loadSettings.findByGroup(GROUP)).thenReturn(Optional.of(new BillingSettings(GROUP, 5)));

        run();

        verify(saveCharge).saveAll(argThat(list -> list.get(0).dueDate().equals(LocalDate.of(2027, 1, 5))));
    }

    @Test
    void appliesTheManagersMonthDecisions() {
        withMembers(memberA);
        when(listMemberSettings.findByGroupAndMonth(GROUP, JAN))
                .thenReturn(List.of(new MemberMonthSetting(memberA, MonthTreatment.EXEMPT, null, null)));

        GenerateMonthChargesResult result = run();

        assertThat(result.created()).isZero();
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void nonManagerCannotGenerate() {
        doThrow(new IllegalStateException("não é gestor")).when(managerAccess).requireManager(MANAGER, GROUP);

        assertThatThrownBy(this::run).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(saveCharge, memberLookup);
    }
}
