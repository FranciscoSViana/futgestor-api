package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReportCalculatorsTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();

    private Charge fee(UUID member, YearMonth month, LocalDate due, String amount) {
        return Charge.issue(group, member, month, due,
                List.of(ChargeLine.monthlyFee("Mensalidade " + month, new BigDecimal(amount))));
    }

    @Test
    void delinquencyGroupsByMemberAndCountsDaysFromTheOldestCharge() {
        LocalDate asOf = LocalDate.of(2027, 3, 1);
        Charge jan = fee(ana, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10), "70");
        Charge feb = fee(ana, YearMonth.of(2027, 2), LocalDate.of(2027, 2, 10), "70").applyPayment(new BigDecimal("20"));

        List<MemberDebt> debts = DelinquencyCalculator.calculate(List.of(jan, feb), asOf);

        assertThat(debts).hasSize(1);
        MemberDebt debt = debts.get(0);
        assertThat(debt.memberId()).isEqualTo(ana);
        assertThat(debt.overdueCharges()).isEqualTo(2);
        assertThat(debt.outstanding()).isEqualByComparingTo("120.00");
        assertThat(debt.oldestDueDate()).isEqualTo(LocalDate.of(2027, 1, 10));
        assertThat(debt.daysLate()).isEqualTo(50);
    }

    @Test
    void delinquencyIgnoresPaidCancelledNotYetDueAndDueTodayCharges() {
        LocalDate asOf = LocalDate.of(2027, 2, 10);
        Charge paid = fee(ana, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10), "70").applyPayment(new BigDecimal("70"));
        Charge cancelled = fee(bruno, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10), "70").cancel();
        Charge dueToday = fee(ana, YearMonth.of(2027, 2), LocalDate.of(2027, 2, 10), "70");
        Charge future = fee(bruno, YearMonth.of(2027, 3), LocalDate.of(2027, 3, 10), "70");

        assertThat(DelinquencyCalculator.calculate(List.of(paid, cancelled, dueToday, future), asOf)).isEmpty();
    }

    @Test
    void delinquencyOrdersTheMostLateFirstThenTheBiggestDebt() {
        LocalDate asOf = LocalDate.of(2027, 3, 1);
        Charge anaLate = fee(ana, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10), "70");
        Charge brunoLessLate = fee(bruno, YearMonth.of(2027, 2), LocalDate.of(2027, 2, 10), "500");

        List<MemberDebt> debts = DelinquencyCalculator.calculate(List.of(brunoLessLate, anaLate), asOf);

        assertThat(debts).extracting(MemberDebt::memberId).containsExactly(ana, bruno);
    }

    @Test
    void collectionSumsActiveChargesByKindAndStatusExcludingTheCancelled() {
        YearMonth month = YearMonth.of(2027, 1);
        UUID event = UUID.randomUUID();
        Charge paidFee = fee(ana, month, LocalDate.of(2027, 1, 10), "70").applyPayment(new BigDecimal("70"));
        Charge partialEvent = Charge.forEvent(group, ana, month, LocalDate.of(2027, 2, 10), event, "Churrasco",
                new BigDecimal("150")).applyPayment(new BigDecimal("50"));
        Charge cancelled = fee(bruno, month, LocalDate.of(2027, 1, 10), "30").cancel();

        MonthCollection collection = CollectionCalculator.summarize(month, List.of(paidFee, partialEvent, cancelled));

        assertThat(collection.billed()).isEqualByComparingTo("220.00");
        assertThat(collection.paid()).isEqualByComparingTo("120.00");
        assertThat(collection.outstanding()).isEqualByComparingTo("100.00");
        assertThat(collection.chargeCount()).isEqualTo(2);
        assertThat(collection.cancelledCount()).isEqualTo(1);
        assertThat(collection.billedByKind().get(ChargeKind.MONTHLY_FEE)).isEqualByComparingTo("70.00");
        assertThat(collection.billedByKind().get(ChargeKind.EVENT)).isEqualByComparingTo("150.00");
        assertThat(collection.billedByKind().get(ChargeKind.SURCHARGE)).isEqualByComparingTo("0.00");
        assertThat(collection.countByStatus())
                .containsEntry(ChargeStatus.PAID, 1)
                .containsEntry(ChargeStatus.PARTIALLY_PAID, 1)
                .containsEntry(ChargeStatus.OPEN, 0)
                .containsEntry(ChargeStatus.CANCELLED, 1);
    }

    @Test
    void anEmptyMonthHasEverythingAtZero() {
        MonthCollection collection = CollectionCalculator.summarize(YearMonth.of(2027, 5), List.of());

        assertThat(collection.billed()).isEqualByComparingTo("0.00");
        assertThat(collection.chargeCount()).isZero();
        assertThat(collection.billedByKind()).hasSize(ChargeKind.values().length);
        assertThat(collection.countByStatus()).hasSize(ChargeStatus.values().length);
    }
}
