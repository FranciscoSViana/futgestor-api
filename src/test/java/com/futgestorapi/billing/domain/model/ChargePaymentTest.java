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

class ChargePaymentTest {

    private static Charge charge70() {
        return Charge.issue(new GroupId(UUID.randomUUID()), UUID.randomUUID(), YearMonth.of(2027, 1),
                LocalDate.of(2027, 1, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade", null, new BigDecimal("70.00"))));
    }

    @Test
    void partialThenFullPaymentMovesTheStatus() {
        Charge partial = charge70().applyPayment(new BigDecimal("30.00"));
        assertThat(partial.status()).isEqualTo(ChargeStatus.PARTIALLY_PAID);
        assertThat(partial.outstanding()).isEqualByComparingTo("40.00");

        Charge paid = partial.applyPayment(new BigDecimal("40.00"));
        assertThat(paid.status()).isEqualTo(ChargeStatus.PAID);
        assertThat(paid.outstanding()).isEqualByComparingTo("0");
    }

    @Test
    void rejectsPaymentAboveOutstandingZeroNegativeAndOnCancelledCharge() {
        assertThatThrownBy(() -> charge70().applyPayment(new BigDecimal("70.01")))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> charge70().applyPayment(BigDecimal.ZERO))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> charge70().applyPayment(new BigDecimal("-1")))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> charge70().cancel().applyPayment(BigDecimal.TEN))
                .isInstanceOf(InvalidChargeStateException.class);
    }
}
