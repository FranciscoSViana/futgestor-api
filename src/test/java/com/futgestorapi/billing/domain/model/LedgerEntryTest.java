package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LedgerEntryTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final UUID MEMBER = UUID.randomUUID();
    private static final UUID CHARGE = UUID.randomUUID();
    private static final LocalDate DAY = LocalDate.of(2027, 1, 10);
    private static final Instant NOW = Instant.parse("2027-01-10T12:00:00Z");

    private static LedgerEntry payment(BigDecimal amount, String note) {
        return LedgerEntry.payment(LedgerEntryId.newId(), GROUP, MEMBER, CHARGE, amount, DAY,
                PaymentMethod.PIX, note, "gestor@web.test", NOW);
    }

    private static void assertRule(Runnable action, String code) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(BusinessRuleException.class, e -> assertThat(e.code()).isEqualTo(code));
    }

    @Test
    void paymentNormalizesAmountToTwoDecimalsAndAddsToBalance() {
        LedgerEntry entry = payment(new BigDecimal("70"), "  pix do João  ");

        assertThat(entry.amount()).isEqualByComparingTo("70.00");
        assertThat(entry.amount().scale()).isEqualTo(2);
        assertThat(entry.signedAmount()).isEqualByComparingTo("70.00");
        assertThat(entry.note()).isEqualTo("pix do João");
        assertThat(entry.kind()).isEqualTo(LedgerEntryKind.PAYMENT);
        assertThat(entry.reversesEntryId()).isNull();
    }

    @Test
    void paymentWithoutChargeIsAllowedAsMemberCredit() {
        LedgerEntry entry = LedgerEntry.payment(LedgerEntryId.newId(), GROUP, MEMBER, null,
                new BigDecimal("30.00"), DAY, PaymentMethod.CASH, null, "gestor@web.test", NOW);

        assertThat(entry.chargeId()).isNull();
        assertThat(entry.note()).isNull();
    }

    @Test
    void rejectsZeroNegativeTooPreciseAndHugeAmounts() {
        assertRule(() -> payment(BigDecimal.ZERO, null), "LEDGER_INVALID_AMOUNT");
        assertRule(() -> payment(new BigDecimal("-1.00"), null), "LEDGER_INVALID_AMOUNT");
        assertRule(() -> payment(new BigDecimal("10.005"), null), "LEDGER_INVALID_AMOUNT");
        assertRule(() -> payment(new BigDecimal("10000000000.00"), null), "LEDGER_INVALID_AMOUNT");
        assertRule(() -> payment(null, null), "LEDGER_INVALID_AMOUNT");
    }

    @Test
    void rejectsBlankRecorderAndLongNote() {
        assertRule(() -> LedgerEntry.payment(LedgerEntryId.newId(), GROUP, MEMBER, CHARGE, BigDecimal.TEN, DAY,
                PaymentMethod.PIX, null, "  ", NOW), "LEDGER_RECORDER_REQUIRED");
        assertRule(() -> payment(BigDecimal.TEN, "x".repeat(201)), "LEDGER_NOTE_TOO_LONG");
    }

    @Test
    void reversalCopiesTheOriginalAndSubtractsFromBalance() {
        LedgerEntry original = payment(new BigDecimal("70.00"), null);

        LedgerEntry reversal = LedgerEntry.reversalOf(LedgerEntryId.newId(), original, DAY.plusDays(1),
                "lançado por engano", "gestor@web.test", NOW);

        assertThat(reversal.kind()).isEqualTo(LedgerEntryKind.REVERSAL);
        assertThat(reversal.reversesEntryId()).isEqualTo(original.id().value());
        assertThat(reversal.memberId()).isEqualTo(original.memberId());
        assertThat(reversal.chargeId()).isEqualTo(original.chargeId());
        assertThat(reversal.amount()).isEqualByComparingTo("70.00");
        assertThat(reversal.signedAmount()).isEqualByComparingTo("-70.00");
        assertThat(original.signedAmount().add(reversal.signedAmount())).isEqualByComparingTo("0");
    }

    @Test
    void cannotReverseAReversalOrReverseBeforeThePayment() {
        LedgerEntry original = payment(new BigDecimal("70.00"), null);
        LedgerEntry reversal = LedgerEntry.reversalOf(LedgerEntryId.newId(), original, DAY, null,
                "gestor@web.test", NOW);

        assertRule(() -> LedgerEntry.reversalOf(LedgerEntryId.newId(), reversal, DAY, null,
                "gestor@web.test", NOW), "LEDGER_ENTRY_NOT_REVERSIBLE");
        assertRule(() -> LedgerEntry.reversalOf(LedgerEntryId.newId(), original, DAY.minusDays(1), null,
                "gestor@web.test", NOW), "LEDGER_REVERSAL_BEFORE_PAYMENT");
    }

    @Test
    void linkConsistencyIsEnforcedByTheConstructor() {
        assertRule(() -> new LedgerEntry(LedgerEntryId.newId(), GROUP, MEMBER, CHARGE, LedgerEntryKind.PAYMENT,
                        BigDecimal.TEN, DAY, PaymentMethod.PIX, null, UUID.randomUUID(), "gestor@web.test", NOW),
                "LEDGER_INVALID_LINK");
        assertRule(() -> new LedgerEntry(LedgerEntryId.newId(), GROUP, MEMBER, CHARGE, LedgerEntryKind.REVERSAL,
                        BigDecimal.TEN, DAY, PaymentMethod.PIX, null, null, "gestor@web.test", NOW),
                "LEDGER_INVALID_LINK");
    }

    @Test
    void toStringDoesNotLeakTheNoteOrThePerson() {
        LedgerEntry entry = payment(new BigDecimal("70.00"), "observação sigilosa");

        assertThat(entry.toString()).doesNotContain("observação sigilosa").doesNotContain("gestor@web.test");
    }
}
