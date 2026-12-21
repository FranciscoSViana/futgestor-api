package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.SetOpeningBalanceCommand;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.application.result.SetOpeningBalanceResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.BillableMemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SetOpeningBalanceServiceTest {

    private static final LocalDate CUTOFF = LocalDate.of(2027, 1, 1);
    private static final YearMonth PREVIOUS = YearMonth.of(2026, 12);
    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final BillableMemberLookup members = mock(BillableMemberLookup.class);
    private final ListChargesPort listCharges = mock(ListChargesPort.class);
    private final SaveChargePort saveCharge = mock(SaveChargePort.class);
    private final ListLedgerEntriesPort listLedger = mock(ListLedgerEntriesPort.class);
    private final SaveLedgerEntryPort saveLedger = mock(SaveLedgerEntryPort.class);
    private final MonthClosureGuardService monthGuard = mock(MonthClosureGuardService.class);

    private final SetOpeningBalanceService service = new SetOpeningBalanceService(managerAccess, members, listCharges, saveCharge, listLedger, saveLedger, monthGuard);

    @BeforeEach
    void setUp() {
        when(members.findAllOf(group)).thenReturn(List.of(
                new BillableMember(member, LocalDate.of(2020, 1, 1), false, BillableMemberStatus.ACTIVE)));
        when(saveCharge.save(any(Charge.class))).thenAnswer(call -> call.getArgument(0));
    }

    private SetOpeningBalanceCommand command(OpeningBalanceType type, String amount, LocalDate cutoff, String note) {
        return new SetOpeningBalanceCommand(group, member, type, new BigDecimal(amount), cutoff, note, MANAGER);
    }

    private static void assertCode(Throwable thrown, String code) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessRuleException.class,
                exception -> assertThat(exception.code()).isEqualTo(code));
    }

    private Charge existingOpeningCharge() {
        return Charge.openingBalance(group, member, PREVIOUS, CUTOFF, "Saldo inicial", new BigDecimal("10.00"));
    }

    private LedgerEntry existingOpeningCredit() {
        return LedgerEntry.openingCredit(LedgerEntryId.newId(), group, member, new BigDecimal("30.00"), CUTOFF,
                null, MANAGER, Instant.now());
    }

    @Test
    void debtBecomesAChargeInTheMonthBeforeTheCutoff() {
        SetOpeningBalanceResult result = service.execute(command(OpeningBalanceType.DEBT, "150.00", CUTOFF, null));

        ArgumentCaptor<Charge> captor = ArgumentCaptor.forClass(Charge.class);
        verify(saveCharge).save(captor.capture());
        Charge saved = captor.getValue();
        assertThat(saved.isOpeningBalance()).isTrue();
        assertThat(saved.month()).isEqualTo(PREVIOUS);
        assertThat(saved.dueDate()).isEqualTo(CUTOFF);
        assertThat(saved.total()).isEqualByComparingTo("150.00");
        assertThat(saved.lines().get(0).description()).isEqualTo("Saldo inicial");
        assertThat(result.chargeId()).isEqualTo(saved.id().value());
        assertThat(result.entryId()).isNull();
        assertThat(result.referenceMonth()).isEqualTo(PREVIOUS);
        verifyNoInteractions(saveLedger);
    }

    @Test
    @SuppressWarnings("unchecked")
    void creditBecomesAnOpeningCreditEntryOnTheCutoffDate() {
        SetOpeningBalanceResult result = service.execute(command(OpeningBalanceType.CREDIT, "80.00", CUTOFF, null));

        ArgumentCaptor<List<LedgerEntry>> captor = ArgumentCaptor.forClass(List.class);
        verify(saveLedger).saveAll(captor.capture());
        assertThat(captor.getValue()).singleElement().satisfies(entry -> {
            assertThat(entry.kind()).isEqualTo(LedgerEntryKind.OPENING_CREDIT);
            assertThat(entry.amount()).isEqualByComparingTo("80.00");
            assertThat(entry.occurredOn()).isEqualTo(CUTOFF);
            assertThat(entry.chargeId()).isNull();
            assertThat(entry.note()).isEqualTo("Saldo inicial");
            assertThat(entry.recordedBy()).isEqualTo(MANAGER);
        });
        assertThat(result.entryId()).isNotNull();
        assertThat(result.chargeId()).isNull();
        verifyNoInteractions(saveCharge);
    }

    @Test
    void cutoffMustBeTheFirstDayOfAMonth() {
        assertThatThrownBy(() -> service.execute(
                command(OpeningBalanceType.DEBT, "10.00", LocalDate.of(2027, 1, 15), null)))
                .satisfies(thrown -> assertCode(thrown, "OPENING_CUTOFF_NOT_MONTH_START"));
        verifyNoInteractions(saveCharge, saveLedger);
    }

    @Test
    void invalidAmountsAreRejected() {
        assertThatThrownBy(() -> service.execute(command(OpeningBalanceType.DEBT, "10.001", CUTOFF, null)))
                .satisfies(thrown -> assertCode(thrown, "LEDGER_INVALID_AMOUNT"));
        assertThatThrownBy(() -> service.execute(command(OpeningBalanceType.CREDIT, "0", CUTOFF, null)))
                .satisfies(thrown -> assertCode(thrown, "LEDGER_INVALID_AMOUNT"));
        verifyNoInteractions(saveCharge, saveLedger);
    }

    @Test
    void memberOutsideTheGroupIsRejected() {
        when(members.findAllOf(group)).thenReturn(List.of());

        assertThatThrownBy(() -> service.execute(command(OpeningBalanceType.DEBT, "10.00", CUTOFF, null)))
                .satisfies(thrown -> assertCode(thrown, "MEMBER_NOT_IN_GROUP"));
        verifyNoInteractions(saveCharge, saveLedger);
    }

    @Test
    void secondOpeningBalanceIsRejectedWhenAnOpeningChargeExists() {
        when(listCharges.findByGroupAndMember(group, member)).thenReturn(List.of(existingOpeningCharge()));

        assertThatThrownBy(() -> service.execute(command(OpeningBalanceType.CREDIT, "10.00", CUTOFF, null)))
                .satisfies(thrown -> assertCode(thrown, "OPENING_BALANCE_ALREADY_SET"));
        verifyNoInteractions(saveLedger);
        verify(saveCharge, never()).save(any(Charge.class));
    }

    @Test
    void secondOpeningBalanceIsRejectedWhenAnOpeningCreditStands() {
        when(listLedger.findByGroupAndMember(group, member)).thenReturn(List.of(existingOpeningCredit()));

        assertThatThrownBy(() -> service.execute(command(OpeningBalanceType.DEBT, "10.00", CUTOFF, null)))
                .satisfies(thrown -> assertCode(thrown, "OPENING_BALANCE_ALREADY_SET"));
        verify(saveCharge, never()).save(any(Charge.class));
    }

    @Test
    void aReversedOpeningCreditAllowsANewOpeningBalance() {
        LedgerEntry credit = existingOpeningCredit();
        LedgerEntry reversal = LedgerEntry.reversalOf(LedgerEntryId.newId(), credit, CUTOFF, null, MANAGER, Instant.now());
        when(listLedger.findByGroupAndMember(group, member)).thenReturn(List.of(credit, reversal));

        SetOpeningBalanceResult result = service.execute(command(OpeningBalanceType.DEBT, "25.00", CUTOFF, "acerto"));

        assertThat(result.chargeId()).isNotNull();
        verify(saveCharge).save(any(Charge.class));
    }

    @Test
    void debtIsRejectedWhenThePreviousMonthIsAlreadyBilled() {
        Charge regular = Charge.issue(group, member, PREVIOUS, LocalDate.of(2026, 12, 10),
                List.of(ChargeLine.monthlyFee("Mensalidade", new BigDecimal("60.00"))));
        when(listCharges.findByGroupAndMember(group, member)).thenReturn(List.of(regular));

        assertThatThrownBy(() -> service.execute(command(OpeningBalanceType.DEBT, "10.00", CUTOFF, null)))
                .satisfies(thrown -> assertCode(thrown, "OPENING_MONTH_ALREADY_BILLED"));
        verify(saveCharge, never()).save(any(Charge.class));
    }

    @Test
    void nonManagerIsBlockedBeforeAnythingIsRead() {
        doThrow(new IllegalStateException("sem acesso")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(command(OpeningBalanceType.DEBT, "10.00", CUTOFF, null)))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(listCharges, listLedger, saveCharge, saveLedger);
    }
}
