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

class ChargeEventTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();
    private final UUID event = UUID.randomUUID();
    private final YearMonth month = YearMonth.of(2027, 1);
    private final LocalDate due = LocalDate.of(2027, 2, 10);

    private Charge eventCharge() {
        return Charge.forEvent(group, member, month, due, event, "Churrasco 23/01", new BigDecimal("150"));
    }

    @Test
    void eventChargeCarriesTheEventAndASingleEventLine() {
        Charge charge = eventCharge();

        assertThat(charge.eventId()).isEqualTo(event);
        assertThat(charge.isEventCharge()).isTrue();
        assertThat(charge.lines()).hasSize(1);
        assertThat(charge.lines().get(0).kind()).isEqualTo(ChargeKind.EVENT);
        assertThat(charge.lines().get(0).sourceId()).isEqualTo(event);
        assertThat(charge.total()).isEqualByComparingTo("150.00");
        assertThat(charge.status()).isEqualTo(ChargeStatus.OPEN);
    }

    @Test
    void theOldNineArgumentConstructorStillMeansNoEvent() {
        Charge charge = new Charge(ChargeId.newId(), group, member, month, due,
                List.of(ChargeLine.monthlyFee("Mensalidade 01/2027", new BigDecimal("70"))), BigDecimal.ZERO,
                false, null);

        assertThat(charge.eventId()).isNull();
        assertThat(charge.isEventCharge()).isFalse();
    }

    @Test
    void anEventLineWithoutTheEventIsRejected() {
        assertThatThrownBy(() -> Charge.issue(group, member, month, due,
                List.of(ChargeLine.event(event, "Churrasco", BigDecimal.TEN))))
                .isInstanceOf(InvalidChargeDataException.class);
    }

    @Test
    void anEventChargeCannotMixOtherLinesOrBeAnAdjustment() {
        assertThatThrownBy(() -> new Charge(ChargeId.newId(), group, member, month, due,
                List.of(ChargeLine.monthlyFee("Mensalidade", BigDecimal.TEN)), BigDecimal.ZERO, false, null, event))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> new Charge(ChargeId.newId(), group, member, month, due,
                List.of(ChargeLine.event(event, "Churrasco", BigDecimal.TEN)), BigDecimal.ZERO, false,
                ChargeId.newId(), event))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> Charge.forEvent(group, member, month, due, null, "Churrasco", BigDecimal.TEN))
                .isInstanceOf(InvalidChargeDataException.class);
    }

    @Test
    void anEventChargeIsNeitherRecalculatedNorAdjusted() {
        Charge charge = eventCharge();

        assertThatThrownBy(() -> charge.replaceLines(List.of(ChargeLine.event(event, "Outro", BigDecimal.ONE))))
                .isInstanceOf(InvalidChargeStateException.class);
        assertThatThrownBy(() -> Charge.adjustmentFor(charge.applyPayment(BigDecimal.ONE), "Dif", BigDecimal.TEN, due))
                .isInstanceOf(InvalidChargeStateException.class);
    }

    @Test
    void theEventSurvivesPaymentReversalDueDateChangeAndCancellation() {
        Charge paid = eventCharge().applyPayment(new BigDecimal("50"));

        assertThat(paid.eventId()).isEqualTo(event);
        assertThat(paid.reversePayment(new BigDecimal("50")).eventId()).isEqualTo(event);
        assertThat(paid.changeDueDate(LocalDate.of(2027, 3, 1)).eventId()).isEqualTo(event);
        assertThat(eventCharge().cancel().eventId()).isEqualTo(event);
        assertThat(eventCharge().cancel().status()).isEqualTo(ChargeStatus.CANCELLED);
    }
}
