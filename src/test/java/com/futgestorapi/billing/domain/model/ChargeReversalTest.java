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

class ChargeReversalTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    private Charge charge() {
        return Charge.issue(group, member, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade", null, new BigDecimal("70.00"))));
    }

    @Test
    void reversingReopensThePaidAmountAndRecalculatesStatus() {
        Charge paid = charge().applyPayment(new BigDecimal("70.00"));
        assertThat(paid.status()).isEqualTo(ChargeStatus.PAID);

        Charge partial = paid.reversePayment(new BigDecimal("30.00"));
        assertThat(partial.paidAmount()).isEqualByComparingTo("40.00");
        assertThat(partial.status()).isEqualTo(ChargeStatus.PARTIALLY_PAID);

        Charge open = partial.reversePayment(new BigDecimal("40.00"));
        assertThat(open.status()).isEqualTo(ChargeStatus.OPEN);
        assertThat(open.outstanding()).isEqualByComparingTo("70.00");
    }

    @Test
    void cannotReverseMoreThanWasPaidOrANonPositiveAmount() {
        Charge paid = charge().applyPayment(new BigDecimal("30.00"));

        assertThatThrownBy(() -> paid.reversePayment(new BigDecimal("30.01")))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> paid.reversePayment(BigDecimal.ZERO))
                .isInstanceOf(InvalidChargeDataException.class);
    }

    @Test
    void cancelledChargeHasNothingToReverse() {
        Charge cancelled = charge().cancel();

        assertThatThrownBy(() -> cancelled.reversePayment(new BigDecimal("1.00")))
                .isInstanceOf(InvalidChargeStateException.class);
    }
}
