package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ReverseLedgerEntryCommand;
import com.futgestorapi.billing.application.port.out.*;
import com.futgestorapi.billing.application.result.ReverseLedgerEntryResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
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

class ReverseLedgerEntryServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-10T12:00:00Z");
    private static final LocalDate PAID_ON = LocalDate.of(2026, 1, 10);
    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadLedgerEntryPort loadEntries = mock(LoadLedgerEntryPort.class);
    private final ListLedgerEntriesPort listEntries = mock(ListLedgerEntriesPort.class);
    private final LoadChargePort loadCharge = mock(LoadChargePort.class);
    private final SaveChargePort saveCharge = mock(SaveChargePort.class);
    private final SaveLedgerEntryPort saveEntries = mock(SaveLedgerEntryPort.class);
    private final MonthClosureGuardService monthGuard = mock(MonthClosureGuardService.class);

    private final ReverseLedgerEntryService service = new ReverseLedgerEntryService(managerAccess, loadEntries, listEntries, loadCharge, saveCharge, saveEntries, monthGuard);

    @BeforeEach
    void stubSaveCharge() {
        when(saveCharge.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Charge openCharge() {
        return Charge.issue(group, member, YearMonth.of(2026, 1), LocalDate.of(2026, 1, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade", null, new BigDecimal("70.00"))));
    }

    private LedgerEntry payment(UUID chargeId, String amount) {
        return LedgerEntry.payment(LedgerEntryId.newId(), group, member, chargeId, new BigDecimal(amount), PAID_ON,
                PaymentMethod.PIX, null, MANAGER, NOW);
    }

    private LedgerEntry application(UUID chargeId, String amount) {
        return LedgerEntry.creditApplication(LedgerEntryId.newId(), group, member, chargeId,
                new BigDecimal(amount), PAID_ON, "sistema", NOW);
    }

    private void found(LedgerEntry entry) {
        when(loadEntries.findByIdAndGroup(entry.id(), group)).thenReturn(Optional.of(entry));
    }

    private void lockedCharge(Charge charge) {
        when(loadCharge.findByIdAndGroupForUpdate(charge.id(), group)).thenReturn(Optional.of(charge));
    }

    private ReverseLedgerEntryResult reverse(LedgerEntry entry) {
        return service.execute(new ReverseLedgerEntryCommand(group, entry.id().value(), null, "engano", MANAGER));
    }

    private static void assertCode(Throwable thrown, String code) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessRuleException.class,
                exception -> assertThat(exception.code()).isEqualTo(code));
    }

    @Test
    void reversingAPaymentOnAChargeReopensIt() {
        Charge paid = openCharge().applyPayment(new BigDecimal("70.00"));
        LedgerEntry original = payment(paid.id().value(), "70.00");
        found(original);
        lockedCharge(paid);

        ReverseLedgerEntryResult result = reverse(original);

        assertThat(result.chargeStatus()).isEqualTo(ChargeStatus.OPEN);
        assertThat(result.chargeOutstanding()).isEqualByComparingTo("70.00");
        verify(saveEntries).saveAll(argThat((List<LedgerEntry> entries) -> entries.size() == 1
                && entries.get(0).kind() == LedgerEntryKind.REVERSAL
                && entries.get(0).reversesEntryId().equals(original.id().value())));
    }

    @Test
    void reversingACreditApplicationReopensTheChargeToo() {
        Charge paid = openCharge().applyPayment(new BigDecimal("70.00"));
        LedgerEntry original = application(paid.id().value(), "70.00");
        found(original);
        lockedCharge(paid);

        ReverseLedgerEntryResult result = reverse(original);

        assertThat(result.chargeStatus()).isEqualTo(ChargeStatus.OPEN);
        verify(saveEntries).saveAll(argThat((List<LedgerEntry> entries) ->
                entries.get(0).kind() == LedgerEntryKind.REVERSAL));
    }

    @Test
    void reversingUnusedCreditNeedsNoCharge() {
        LedgerEntry original = payment(null, "50.00");
        found(original);
        when(listEntries.findByGroupAndMember(group, member)).thenReturn(List.of(original));

        ReverseLedgerEntryResult result = reverse(original);

        assertThat(result.chargeId()).isNull();
        verify(saveEntries).saveAll(any());
        verifyNoInteractions(loadCharge);
    }

    @Test
    void creditAlreadyConsumedCannotBeReversed() {
        LedgerEntry credit = payment(null, "100.00");
        LedgerEntry consumed = application(UUID.randomUUID(), "70.00");
        found(credit);
        when(listEntries.findByGroupAndMember(group, member)).thenReturn(List.of(consumed, credit));

        assertThatThrownBy(() -> reverse(credit)).satisfies(thrown -> assertCode(thrown, "REVERSAL_EXCEEDS_CREDIT"));
        verify(saveEntries, never()).saveAll(any());
    }

    @Test
    void anEntryCanOnlyBeReversedOnce() {
        LedgerEntry original = payment(null, "50.00");
        found(original);
        when(loadEntries.isReversed(original.id())).thenReturn(true);

        assertThatThrownBy(() -> reverse(original)).satisfies(thrown -> assertCode(thrown, "ENTRY_ALREADY_REVERSED"));
        verify(saveEntries, never()).saveAll(any());
    }

    @Test
    void entryOfAnotherGroupOrMissingIsNotFound() {
        LedgerEntry original = payment(null, "50.00");
        when(loadEntries.findByIdAndGroup(original.id(), group)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reverse(original)).isInstanceOf(NotFoundException.class);
        verify(saveEntries, never()).saveAll(any());
    }

    @Test
    void reversalDateCannotBeInTheFuture() {
        LedgerEntry original = payment(null, "50.00");

        assertThatThrownBy(() -> service.execute(
                new ReverseLedgerEntryCommand(group, original.id().value(), LocalDate.of(2099, 1, 1), null, MANAGER)))
                .satisfies(thrown -> assertCode(thrown, "REVERSAL_IN_FUTURE"));
        verifyNoInteractions(loadEntries);
    }

    @Test
    void nonManagerCannotReverse() {
        LedgerEntry original = payment(null, "50.00");
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> reverse(original)).isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(loadEntries, saveEntries, saveCharge);
    }
}
