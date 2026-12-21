package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChargeLineTest {

    @Test
    void normalizesDescriptionAndAmountScale() {
        ChargeLine line = ChargeLine.monthlyFee("  Mensalidade  ", new BigDecimal("70"));

        assertThat(line.description()).isEqualTo("Mensalidade");
        assertThat(line.amount()).isEqualTo(new BigDecimal("70.00"));
        assertThat(line.kind()).isEqualTo(ChargeKind.MONTHLY_FEE);
        assertThat(line.sourceId()).isNull();
    }

    @Test
    void surchargeKeepsItsSource() {
        UUID source = UUID.randomUUID();

        assertThat(ChargeLine.surcharge(source, "Churrasco", BigDecimal.TEN).sourceId()).isEqualTo(source);
    }

    @Test
    void rejectsZeroNegativeAndMissingValues() {
        assertThatThrownBy(() -> ChargeLine.monthlyFee("M", BigDecimal.ZERO))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> ChargeLine.monthlyFee("M", new BigDecimal("-1")))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> ChargeLine.monthlyFee("M", null)).isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> new ChargeLine(null, "M", null, BigDecimal.TEN))
                .isInstanceOf(InvalidChargeDataException.class);
    }

    @Test
    void rejectsBlankAndTooLongDescriptions() {
        assertThatThrownBy(() -> ChargeLine.monthlyFee("  ", BigDecimal.TEN))
                .isInstanceOf(InvalidChargeDataException.class);
        assertThatThrownBy(() -> ChargeLine.monthlyFee("x".repeat(121), BigDecimal.TEN))
                .isInstanceOf(InvalidChargeDataException.class);
    }
}
