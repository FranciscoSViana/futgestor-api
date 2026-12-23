package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.result.MemberStatementResult;
import com.futgestorapi.billing.domain.exception.BillingMemberNotLinkedException;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.MyMemberLookup;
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
import static org.mockito.Mockito.*;

class GetMyStatementServiceTest {

    private static final Instant NOW = Instant.parse("2027-02-10T12:00:00Z");
    private static final LocalDate DAY = LocalDate.of(2027, 2, 10);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    private final MyMemberLookup myMemberLookup = mock(MyMemberLookup.class);
    private final ListChargesPort listCharges = mock(ListChargesPort.class);
    private final ListLedgerEntriesPort listEntries = mock(ListLedgerEntriesPort.class);
    private final GetMyStatementService service = new GetMyStatementService(myMemberLookup, listCharges, listEntries);

    private Charge charge(int month) {
        return Charge.issue(group, member, YearMonth.of(2027, month), LocalDate.of(2027, month, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade", null, new BigDecimal("70.00"))));
    }

    @Test
    void givesTheStatementOfTheLinkedMemberOnly() {
        when(myMemberLookup.findMemberId(group, "ana@web.test")).thenReturn(Optional.of(member));
        Charge paid = charge(1).applyPayment(new BigDecimal("70.00"));
        Charge partial = charge(2).applyPayment(new BigDecimal("30.00"));
        when(listCharges.findByGroupAndMember(group, member)).thenReturn(List.of(paid, partial));
        LedgerEntry credit = LedgerEntry.payment(LedgerEntryId.newId(), group, member, null,
                new BigDecimal("50.00"), DAY, PaymentMethod.PIX, null, "gestor@web.test", NOW);
        when(listEntries.findByGroupAndMember(group, member)).thenReturn(List.of(credit));

        MemberStatementResult result = service.execute(group, "ana@web.test");

        assertThat(result.memberId()).isEqualTo(member);
        assertThat(result.totalCharged()).isEqualByComparingTo("140.00");
        assertThat(result.totalPaid()).isEqualByComparingTo("100.00");
        assertThat(result.totalOutstanding()).isEqualByComparingTo("40.00");
        assertThat(result.creditBalance()).isEqualByComparingTo("50.00");
        assertThat(result.charges()).hasSize(2);
        assertThat(result.entries()).hasSize(1);
    }

    @Test
    void accountWithoutALinkedMemberGetsNotLinkedAndNothingIsRead() {
        when(myMemberLookup.findMemberId(group, "novo@web.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(group, "novo@web.test"))
                .isInstanceOf(BillingMemberNotLinkedException.class);
        verifyNoInteractions(listCharges, listEntries);
    }
}
