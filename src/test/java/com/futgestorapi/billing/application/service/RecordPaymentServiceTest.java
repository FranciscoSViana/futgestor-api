package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.RecordPaymentCommand;
import com.futgestorapi.billing.application.port.out.LoadChargePort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.application.result.RecordPaymentResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RecordPaymentServiceTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadChargePort loadCharge = mock(LoadChargePort.class);
    private final SaveChargePort saveCharge = mock(SaveChargePort.class);
    private final SaveLedgerEntryPort saveLedger = mock(SaveLedgerEntryPort.class);
    private final BillableMemberLookup members = mock(BillableMemberLookup.class);
    private final MonthClosureGuardService monthGuard = mock(MonthClosureGuardService.class);

    private final RecordPaymentService service = new RecordPaymentService(managerAccess, loadCharge, saveCharge, saveLedger, members, monthGuard);

    private Charge charge70() {
        return Charge.issue(group, member, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade", null, new BigDecimal("70.00"))));
    }

    private RecordPaymentCommand command(UUID chargeId, String amount, LocalDate day) {
        return new RecordPaymentCommand(group, member, chargeId, new BigDecimal(amount), day, PaymentMethod.PIX,
                "pix", "gestor@web.test");
    }

    private void givenCharge(Charge charge) {
        when(loadCharge.findByIdAndGroupForUpdate(any(), eq(group))).thenReturn(Optional.of(charge));
        when(saveCharge.save(any(Charge.class))).thenAnswer(call -> call.getArgument(0));
    }

    @SuppressWarnings("unchecked")
    private List<LedgerEntry> savedEntries() {
        ArgumentCaptor<List<LedgerEntry>> captor = ArgumentCaptor.forClass(List.class);
        verify(saveLedger).saveAll(captor.capture());
        return captor.getValue();
    }

    @Test
    void partialPaymentLeavesTheChargePartiallyPaid() {
        Charge charge = charge70();
        givenCharge(charge);

        RecordPaymentResult result = service.execute(command(charge.id().value(), "30.00", TODAY));

        assertThat(result.appliedToCharge()).isEqualByComparingTo("30.00");
        assertThat(result.addedToCredit()).isEqualByComparingTo("0");
        assertThat(result.chargeStatus()).isEqualTo(ChargeStatus.PARTIALLY_PAID);
        assertThat(result.chargeOutstanding()).isEqualByComparingTo("40.00");
        assertThat(savedEntries()).singleElement().satisfies(entry -> {
            assertThat(entry.chargeId()).isEqualTo(charge.id().value());
            assertThat(entry.amount()).isEqualByComparingTo("30.00");
        });
    }

    @Test
    void exactPaymentSettlesTheCharge() {
        Charge charge = charge70();
        givenCharge(charge);

        RecordPaymentResult result = service.execute(command(charge.id().value(), "70", TODAY));

        assertThat(result.chargeStatus()).isEqualTo(ChargeStatus.PAID);
        assertThat(savedEntries()).hasSize(1);
    }

    @Test
    void overpaymentSettlesTheChargeAndTheExcessBecomesCredit() {
        Charge charge = charge70();
        givenCharge(charge);

        RecordPaymentResult result = service.execute(command(charge.id().value(), "100.00", TODAY));

        assertThat(result.appliedToCharge()).isEqualByComparingTo("70.00");
        assertThat(result.addedToCredit()).isEqualByComparingTo("30.00");
        assertThat(result.chargeStatus()).isEqualTo(ChargeStatus.PAID);
        List<LedgerEntry> entries = savedEntries();
        assertThat(entries).hasSize(2);
        assertThat(entries.get(0).chargeId()).isEqualTo(charge.id().value());
        assertThat(entries.get(1).chargeId()).isNull();
        assertThat(entries.stream().map(LedgerEntry::amount).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("100.00");
    }

    @Test
    void paidCancelledForeignAndMissingChargesAreRejectedWithoutWriting() {
        Charge paid = charge70().applyPayment(new BigDecimal("70.00"));
        givenCharge(paid);
        assertRule(command(paid.id().value(), "10", TODAY), "CHARGE_ALREADY_PAID");

        Charge cancelled = charge70().cancel();
        givenCharge(cancelled);
        assertRule(command(cancelled.id().value(), "10", TODAY), "CHARGE_CANCELLED");

        Charge ofAnotherMember = Charge.issue(group, UUID.randomUUID(), YearMonth.of(2027, 1),
                LocalDate.of(2027, 1, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade", null, new BigDecimal("70.00"))));
        givenCharge(ofAnotherMember);
        assertRule(command(ofAnotherMember.id().value(), "10", TODAY), "CHARGE_MEMBER_MISMATCH");

        when(loadCharge.findByIdAndGroupForUpdate(any(), eq(group))).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.execute(command(UUID.randomUUID(), "10", TODAY)))
                .isInstanceOf(NotFoundException.class);

        verify(saveCharge, never()).save(any());
        verify(saveLedger, never()).saveAll(any());
    }

    @Test
    void futureDateAndInvalidAmountsAreRejected() {
        Charge charge = charge70();
        givenCharge(charge);

        assertRule(command(charge.id().value(), "10", TODAY.plusDays(1)), "PAYMENT_IN_FUTURE");
        assertRule(command(charge.id().value(), "0", TODAY), "LEDGER_INVALID_AMOUNT");
        assertRule(command(charge.id().value(), "10.005", TODAY), "LEDGER_INVALID_AMOUNT");
        verify(saveLedger, never()).saveAll(any());
    }

    @Test
    void paymentWithoutChargeIsMemberCreditAndRequiresMembership() {
        BillableMember inGroup = mock(BillableMember.class);
        when(inGroup.memberId()).thenReturn(member);
        when(members.findAllOf(group)).thenReturn(List.of(inGroup));

        RecordPaymentResult result = service.execute(command(null, "50.00", TODAY));

        assertThat(result.chargeId()).isNull();
        assertThat(result.addedToCredit()).isEqualByComparingTo("50.00");
        assertThat(savedEntries()).singleElement().satisfies(entry -> assertThat(entry.chargeId()).isNull());
    }

    @Test
    void creditForAMemberOutsideTheGroupIsRejected() {
        when(members.findAllOf(group)).thenReturn(List.of());

        assertRule(command(null, "50.00", TODAY), "MEMBER_NOT_IN_GROUP");
        verify(saveLedger, never()).saveAll(any());
    }

    @Test
    void nonManagerCannotRecordAnything() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(command(UUID.randomUUID(), "10", TODAY)))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(loadCharge, saveCharge, saveLedger);
    }

    private void assertRule(RecordPaymentCommand command, String code) {
        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOfSatisfying(BusinessRuleException.class, e -> assertThat(e.code()).isEqualTo(code));
    }
}
