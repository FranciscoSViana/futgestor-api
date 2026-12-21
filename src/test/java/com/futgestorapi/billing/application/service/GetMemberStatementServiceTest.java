package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetMemberStatementCommand;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.result.MemberStatementResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;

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

class GetMemberStatementServiceTest {

    private static final Instant NOW = Instant.parse("2027-02-10T12:00:00Z");
    private static final LocalDate DAY = LocalDate.of(2027, 2, 10);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final ListChargesPort listCharges = mock(ListChargesPort.class);
    private final ListLedgerEntriesPort listEntries = mock(ListLedgerEntriesPort.class);
    private final GetMemberStatementService service =
            new GetMemberStatementService(managerAccess, listCharges, listEntries);

    private Charge charge(int month) {
        return Charge.issue(group, member, YearMonth.of(2027, month), LocalDate.of(2027, month, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade", null, new BigDecimal("70.00"))));
    }

    private LedgerEntry payment(UUID chargeId, String amount) {
        return LedgerEntry.payment(LedgerEntryId.newId(), group, member, chargeId, new BigDecimal(amount), DAY,
                PaymentMethod.PIX, null, "gestor@web.test", NOW);
    }

    @Test
    void totalsIgnoreCancelledChargesAndCreditIsOnlyEntriesWithoutCharge() {
        Charge paid = charge(1).applyPayment(new BigDecimal("70.00"));
        Charge partial = charge(2).applyPayment(new BigDecimal("30.00"));
        Charge cancelled = charge(3).cancel();
        when(listCharges.findByGroupAndMember(group, member)).thenReturn(List.of(cancelled, partial, paid));

        LedgerEntry onCharge = payment(paid.id().value(), "70.00");
        LedgerEntry credit50 = payment(null, "50.00");
        LedgerEntry credit20 = payment(null, "20.00");
        LedgerEntry reversalOf20 = LedgerEntry.reversalOf(LedgerEntryId.newId(), credit20, DAY, null,
                "gestor@web.test", NOW);
        when(listEntries.findByGroupAndMember(group, member))
                .thenReturn(List.of(reversalOf20, credit20, credit50, onCharge));

        MemberStatementResult result = service.execute(new GetMemberStatementCommand(group, member, "gestor@web.test"));

        assertThat(result.totalCharged()).isEqualByComparingTo("140.00");
        assertThat(result.totalPaid()).isEqualByComparingTo("100.00");
        assertThat(result.totalOutstanding()).isEqualByComparingTo("40.00");
        assertThat(result.creditBalance()).isEqualByComparingTo("50.00");
        assertThat(result.charges()).hasSize(3);
        assertThat(result.charges().get(0).status()).isEqualTo(ChargeStatus.CANCELLED);
        assertThat(result.entries()).hasSize(4);
        assertThat(result.entries().get(0).signedAmount()).isEqualByComparingTo("-20.00");
    }

    @Test
    void emptyHistoryGivesZeroedStatement() {
        when(listCharges.findByGroupAndMember(group, member)).thenReturn(List.of());
        when(listEntries.findByGroupAndMember(group, member)).thenReturn(List.of());

        MemberStatementResult result = service.execute(new GetMemberStatementCommand(group, member, "gestor@web.test"));

        assertThat(result.totalCharged()).isEqualByComparingTo("0");
        assertThat(result.creditBalance()).isEqualByComparingTo("0");
        assertThat(result.charges()).isEmpty();
        assertThat(result.entries()).isEmpty();
    }

    @Test
    void nonManagerCannotReadAStatement() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(new GetMemberStatementCommand(group, member, "comum@web.test")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(listCharges, listEntries);
    }

    @Test
    void creditConsumedByAnApplicationLeavesTheStatementBalance() {
        Charge applied = charge(1).applyPayment(new BigDecimal("70.00"));
        when(listCharges.findByGroupAndMember(group, member)).thenReturn(List.of(applied));
        LedgerEntry credit100 = payment(null, "100.00");
        LedgerEntry application = LedgerEntry.creditApplication(LedgerEntryId.newId(), group, member,
                applied.id().value(), new BigDecimal("70.00"), DAY, "sistema", NOW);
        when(listEntries.findByGroupAndMember(group, member)).thenReturn(List.of(application, credit100));

        MemberStatementResult result = service.execute(new GetMemberStatementCommand(group, member, "gestor@web.test"));

        assertThat(result.creditBalance()).isEqualByComparingTo("30.00");
        assertThat(result.totalOutstanding()).isEqualByComparingTo("0");
    }
}
