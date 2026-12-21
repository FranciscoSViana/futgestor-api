package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;
import com.futgestorapi.billing.domain.exception.InvalidChargeStateException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChargeTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();
    private final YearMonth month = YearMonth.of(2027, 1);
    private final LocalDate due = LocalDate.of(2027, 1, 10);

    private Charge openCharge() {
        return Charge.issue(
                group,
                member,
                month,
                due,
                List.of(
                        ChargeLine.monthlyFee("Mensalidade", new BigDecimal("70")),
                        ChargeLine.surcharge(UUID.randomUUID(), "Churrasco", new BigDecimal("10"))));
    }

    private Charge withPaid(Charge charge, String paid) {
        return new Charge(
                charge.id(),
                charge.groupId(),
                charge.memberId(),
                charge.month(),
                charge.dueDate(),
                charge.lines(),
                new BigDecimal(paid),
                charge.cancelled(),
                charge.adjustsChargeId());
    }

    @Test
    void issuedChargeSumsItsLinesAndStartsOpen() {
        Charge charge = openCharge();

        assertThat(charge.total()).isEqualByComparingTo("80.00");
        assertThat(charge.paidAmount()).isEqualByComparingTo("0.00");
        assertThat(charge.outstanding()).isEqualByComparingTo("80.00");
        assertThat(charge.status()).isEqualTo(ChargeStatus.OPEN);
        assertThat(charge.hasAnyPayment()).isFalse();
    }

    @Test
    void rejectsEmptyLinesAndInconsistentAdjustmentLines() {
        assertThatThrownBy(() -> Charge.issue(group, member, month, due, List.of()))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> Charge.issue(
                group, member, month, due, List.of(ChargeLine.adjustment("Diferença", new BigDecimal("5")))))
                .isInstanceOf(InvalidChargeDataException.class);
    }

    @Test
    void statusFollowsPaymentsAndCancellation() {
        Charge charge = openCharge();

        assertThat(withPaid(charge, "30").status()).isEqualTo(ChargeStatus.PARTIALLY_PAID);
        assertThat(withPaid(charge, "30").outstanding()).isEqualByComparingTo("50.00");
        assertThat(withPaid(charge, "80").status()).isEqualTo(ChargeStatus.PAID);
        assertThat(withPaid(charge, "100").status()).isEqualTo(ChargeStatus.PAID);
        assertThat(withPaid(charge, "100").outstanding()).isEqualByComparingTo("0.00");
        assertThat(charge.cancel().status()).isEqualTo(ChargeStatus.CANCELLED);
    }

    @Test
    void linesCanOnlyBeReplacedWhileThereIsNoPayment() {
        Charge charge = openCharge();
        List<ChargeLine> newLines = List.of(ChargeLine.monthlyFee("Mensalidade", new BigDecimal("80")));

        Charge recalculated = charge.replaceLines(newLines);

        assertThat(recalculated.id()).isEqualTo(charge.id());
        assertThat(recalculated.total()).isEqualByComparingTo("80.00");
        assertThatThrownBy(() -> withPaid(charge, "10").replaceLines(newLines))
                .isInstanceOf(InvalidChargeStateException.class);
        assertThatThrownBy(() -> charge.cancel().replaceLines(newLines))
                .isInstanceOf(InvalidChargeStateException.class);
    }

    @Test
    void adjustmentChargeReferencesTheOriginalAndKeepsOnlyAdjustmentLines() {
        Charge paid = withPaid(openCharge(), "80");
        LocalDate newDue = LocalDate.of(2027, 2, 10);

        Charge adjustment = Charge.adjustmentFor(paid, "Diferença do reajuste", new BigDecimal("10"), newDue);

        assertThat(adjustment.adjustsChargeId()).isEqualTo(paid.id());
        assertThat(adjustment.memberId()).isEqualTo(member);
        assertThat(adjustment.month()).isEqualTo(month);
        assertThat(adjustment.dueDate()).isEqualTo(newDue);
        assertThat(adjustment.total()).isEqualByComparingTo("10.00");
        assertThat(adjustment.lines()).allMatch(line -> line.kind() == ChargeKind.ADJUSTMENT);
        assertThat(adjustment.id()).isNotEqualTo(paid.id());
    }

    @Test
    void adjustmentIsRejectedForCancelledAdjustmentAndNonPositiveDifference() {
        Charge charge = openCharge();
        Charge adjustment = Charge.adjustmentFor(charge, "Diferença", new BigDecimal("10"), due);

        assertThatThrownBy(() -> Charge.adjustmentFor(charge.cancel(), "x", new BigDecimal("10"), due))
                .isInstanceOf(InvalidChargeStateException.class);
        assertThatThrownBy(() -> Charge.adjustmentFor(adjustment, "x", new BigDecimal("10"), due))
                .isInstanceOf(InvalidChargeStateException.class);
        assertThatThrownBy(() -> Charge.adjustmentFor(charge, "x", BigDecimal.ZERO, due))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> adjustment.replaceLines(List.of(ChargeLine.adjustment("y", BigDecimal.ONE))))
                .isInstanceOf(InvalidChargeStateException.class);
    }

    @Test
    void cancelIsOnlyAllowedWithoutPaymentAndOnlyOnce() {
        Charge charge = openCharge();

        assertThat(charge.cancel().cancelled()).isTrue();
        assertThatThrownBy(() -> charge.cancel().cancel()).isInstanceOf(InvalidChargeStateException.class);
        assertThatThrownBy(() -> withPaid(charge, "1").cancel()).isInstanceOf(InvalidChargeStateException.class);
    }

    @Test
    void dueDateCanChangeUnlessPaidOrCancelled() {
        Charge charge = openCharge();
        LocalDate later = LocalDate.of(2027, 1, 20);

        assertThat(charge.changeDueDate(later).dueDate()).isEqualTo(later);
        assertThat(withPaid(charge, "30").changeDueDate(later).dueDate()).isEqualTo(later);
        assertThatThrownBy(() -> withPaid(charge, "80").changeDueDate(later))
                .isInstanceOf(InvalidChargeStateException.class);
        assertThatThrownBy(() -> charge.cancel().changeDueDate(later))
                .isInstanceOf(InvalidChargeStateException.class);
    }

    @Test
    void linesAreCopiedSoTheChargeCannotBeChangedFromOutside() {
        List<ChargeLine> mutable = new java.util.ArrayList<>(List.of(ChargeLine.monthlyFee("M", BigDecimal.TEN)));
        Charge charge = Charge.issue(group, member, month, due, mutable);

        mutable.add(ChargeLine.monthlyFee("Extra", BigDecimal.TEN));

        assertThat(charge.lines()).hasSize(1);
        assertThatThrownBy(() -> charge.lines().add(ChargeLine.monthlyFee("X", BigDecimal.ONE)))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
