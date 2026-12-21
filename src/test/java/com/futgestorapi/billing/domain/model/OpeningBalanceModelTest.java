package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;
import com.futgestorapi.billing.domain.exception.InvalidChargeStateException;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpeningBalanceModelTest {

    private static final LocalDate CUTOFF = LocalDate.of(2027, 1, 1);
    private static final Instant NOW = Instant.parse("2026-12-21T12:00:00Z");

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    private Charge opening(String amount) {
        return Charge.openingBalance(group, member, YearMonth.of(2026, 12), CUTOFF, "Saldo inicial",
                new BigDecimal(amount));
    }

    private LedgerEntry openingCredit(String amount) {
        return LedgerEntry.openingCredit(LedgerEntryId.newId(), group, member, new BigDecimal(amount), CUTOFF,
                "Saldo inicial", "gestor@web.test", NOW);
    }

    @Test
    void openingChargeHasOneOpeningLineAndIsRecognized() {
        Charge charge = opening("150.00");

        assertThat(charge.isOpeningBalance()).isTrue();
        assertThat(charge.total()).isEqualByComparingTo("150.00");
        assertThat(charge.dueDate()).isEqualTo(CUTOFF);
        assertThat(charge.lines()).singleElement().satisfies(line -> assertThat(line.kind()).isEqualTo(ChargeKind.OPENING));
    }

    @Test
    void regularChargeIsNotAnOpeningBalance() {
        Charge charge = Charge.issue(group, member, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10),
                List.of(ChargeLine.monthlyFee("Mensalidade", new BigDecimal("60.00"))));

        assertThat(charge.isOpeningBalance()).isFalse();
    }

    @Test
    void openingLineCannotBeMixedWithOtherLines() {
        assertThatThrownBy(() -> new Charge(ChargeId.newId(), group, member, YearMonth.of(2026, 12), CUTOFF,
                List.of(ChargeLine.openingBalance("Saldo inicial", new BigDecimal("10.00")),
                        ChargeLine.monthlyFee("Mensalidade", new BigDecimal("10.00"))),
                BigDecimal.ZERO, false, null))
                .isInstanceOf(InvalidChargeDataException.class);
    }

    @Test
    void openingChargeIsNeverRecalculated() {
        Charge charge = opening("150.00");

        assertThatThrownBy(() -> charge.replaceLines(
                List.of(ChargeLine.monthlyFee("Mensalidade", new BigDecimal("60.00")))))
                .isInstanceOf(InvalidChargeStateException.class);
    }

    @Test
    void openingChargeAcceptsPaymentLikeAnyOther() {
        Charge paid = opening("150.00").applyPayment(new BigDecimal("50.00"));

        assertThat(paid.status()).isEqualTo(ChargeStatus.PARTIALLY_PAID);
        assertThat(paid.outstanding()).isEqualByComparingTo("100.00");
    }

    @Test
    void openingCreditCountsAsMemberCredit() {
        assertThat(MemberCredit.balance(List.of(openingCredit("80.00")))).isEqualByComparingTo("80.00");
    }

    @Test
    void reversingAnOpeningCreditRemovesIt() {
        LedgerEntry credit = openingCredit("80.00");
        LedgerEntry reversal = LedgerEntry.reversalOf(
                LedgerEntryId.newId(), credit, CUTOFF, null, "gestor@web.test", NOW);

        assertThat(MemberCredit.balance(List.of(credit, reversal))).isEqualByComparingTo("0");
    }

    @Test
    void openingCreditCannotBeLinkedToACharge() {
        assertThatThrownBy(() -> new LedgerEntry(LedgerEntryId.newId(), group, member, UUID.randomUUID(),
                LedgerEntryKind.OPENING_CREDIT, new BigDecimal("10.00"), CUTOFF, PaymentMethod.OTHER, null, null,
                "gestor@web.test", NOW))
                .isInstanceOf(BusinessRuleException.class);
    }
}
