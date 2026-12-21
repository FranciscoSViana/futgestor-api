package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberCreditTest {

    private static final Instant NOW = Instant.parse("2027-02-10T12:00:00Z");
    private static final LocalDate DAY = LocalDate.of(2027, 2, 10);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    private LedgerEntry payment(UUID chargeId, String amount) {
        return LedgerEntry.payment(LedgerEntryId.newId(), group, member, chargeId, new BigDecimal(amount), DAY,
                PaymentMethod.PIX, null, "gestor@web.test", NOW);
    }

    private LedgerEntry application(UUID chargeId, String amount) {
        return LedgerEntry.creditApplication(LedgerEntryId.newId(), group, member, chargeId,
                new BigDecimal(amount), DAY, "sistema", NOW);
    }

    private LedgerEntry reversalOf(LedgerEntry original) {
        return LedgerEntry.reversalOf(LedgerEntryId.newId(), original, DAY, null, "gestor@web.test", NOW);
    }

    @Test
    void creditIsPrepaymentMinusReversalsMinusApplications() {
        LedgerEntry credit100 = payment(null, "100.00");
        LedgerEntry credit20 = payment(null, "20.00");
        LedgerEntry onCharge = payment(UUID.randomUUID(), "70.00");
        LedgerEntry applied = application(UUID.randomUUID(), "70.00");

        BigDecimal balance = MemberCredit.balance(
                List.of(credit100, credit20, reversalOf(credit20), onCharge, applied));

        assertThat(balance).isEqualByComparingTo("30.00");
    }

    @Test
    void reversingAnApplicationGivesTheCreditBack() {
        LedgerEntry credit100 = payment(null, "100.00");
        LedgerEntry applied = application(UUID.randomUUID(), "70.00");

        BigDecimal balance = MemberCredit.balance(List.of(credit100, applied, reversalOf(applied)));

        assertThat(balance).isEqualByComparingTo("100.00");
    }

    @Test
    void reversingAPaymentOnAChargeDoesNotTouchTheCredit() {
        LedgerEntry onCharge = payment(UUID.randomUUID(), "70.00");

        assertThat(MemberCredit.balance(List.of(onCharge, reversalOf(onCharge)))).isEqualByComparingTo("0");
    }

    @Test
    void noEntriesMeansZero() {
        assertThat(MemberCredit.balance(List.of())).isEqualByComparingTo("0");
    }

    @Test
    void creditApplicationWithoutChargeIsRejected() {
        assertThatThrownBy(() -> application(null, "10.00")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void aReversalCannotBeReversed() {
        LedgerEntry reversal = reversalOf(payment(UUID.randomUUID(), "10.00"));

        assertThatThrownBy(() -> reversalOf(reversal)).isInstanceOf(BusinessRuleException.class);
    }
}
