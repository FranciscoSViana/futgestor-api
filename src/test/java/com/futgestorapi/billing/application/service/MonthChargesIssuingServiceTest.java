package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.application.result.GenerateMonthChargesResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class MonthChargesIssuingServiceTest {

    private static final YearMonth MONTH = YearMonth.of(2027, 2);
    private static final Instant NOW = Instant.parse("2027-01-20T12:00:00Z");
    private static final LocalDate DAY = LocalDate.of(2027, 1, 20);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    private final MonthChargesPlanningService planning = mock(MonthChargesPlanningService.class);
    private final ListChargesPort listCharges = mock(ListChargesPort.class);
    private final SaveChargePort saveCharges = mock(SaveChargePort.class);
    private final ListLedgerEntriesPort listEntries = mock(ListLedgerEntriesPort.class);
    private final SaveLedgerEntryPort saveEntries = mock(SaveLedgerEntryPort.class);
    private final MonthClosureGuardService monthGuard = mock(MonthClosureGuardService.class);

    private final MonthChargesIssuingService service = new MonthChargesIssuingService(planning, listCharges, saveCharges, listEntries, saveEntries, monthGuard);

    private Charge fee() {
        return Charge.issue(group, member, MONTH, LocalDate.of(2027, 2, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade", null, new BigDecimal("70.00"))));
    }

    private LedgerEntry prepaid(String amount) {
        return LedgerEntry.payment(LedgerEntryId.newId(), group, member, null, new BigDecimal(amount), DAY,
                PaymentMethod.PIX, null, "gestor@web.test", NOW);
    }

    @Test
    void creditLargerThanTheChargePaysItInFull() {
        Charge charge = fee();
        when(planning.planMonth(group, MONTH)).thenReturn(List.of(charge));
        when(listEntries.findByGroupAndMember(group, member)).thenReturn(List.of(prepaid("100.00")));

        GenerateMonthChargesResult result = service.issue(group, MONTH);

        assertThat(result.created()).isEqualTo(1);
        verify(saveCharges).saveAll(argThat((List<Charge> saved) -> saved.size() == 1
                && saved.get(0).status() == ChargeStatus.PAID
                && saved.get(0).paidAmount().compareTo(new BigDecimal("70.00")) == 0));
        verify(saveEntries).saveAll(argThat((List<LedgerEntry> entries) -> entries.size() == 1
                && entries.get(0).kind() == LedgerEntryKind.CREDIT_APPLICATION
                && entries.get(0).amount().compareTo(new BigDecimal("70.00")) == 0
                && entries.get(0).chargeId().equals(charge.id().value())));
    }

    @Test
    void creditSmallerThanTheChargeLeavesItPartiallyPaid() {
        when(planning.planMonth(group, MONTH)).thenReturn(List.of(fee()));
        when(listEntries.findByGroupAndMember(group, member)).thenReturn(List.of(prepaid("50.00")));

        service.issue(group, MONTH);

        verify(saveCharges).saveAll(argThat((List<Charge> saved) -> saved.get(0).status() == ChargeStatus.PARTIALLY_PAID
                && saved.get(0).outstanding().compareTo(new BigDecimal("20.00")) == 0));
        verify(saveEntries).saveAll(argThat((List<LedgerEntry> entries) ->
                entries.get(0).amount().compareTo(new BigDecimal("50.00")) == 0));
    }

    @Test
    void withoutCreditTheChargeIsSavedOpenAndNoLedgerEntryIsWritten() {
        when(planning.planMonth(group, MONTH)).thenReturn(List.of(fee()));
        when(listEntries.findByGroupAndMember(group, member)).thenReturn(List.of());

        service.issue(group, MONTH);

        verify(saveCharges).saveAll(argThat((List<Charge> saved) -> saved.get(0).status() == ChargeStatus.OPEN));
        verify(saveEntries, never()).saveAll(any());
    }

    @Test
    void membersAlreadyIssuedAreUntouchedAndTheirCreditIsNotConsumed() {
        Charge existing = fee();
        when(planning.planMonth(group, MONTH)).thenReturn(List.of(fee()));
        when(listCharges.findByGroupAndMonth(group, MONTH)).thenReturn(List.of(existing));

        GenerateMonthChargesResult result = service.issue(group, MONTH);

        assertThat(result.created()).isZero();
        verify(saveCharges, never()).saveAll(any());
        verifyNoInteractions(listEntries, saveEntries);
    }
}
