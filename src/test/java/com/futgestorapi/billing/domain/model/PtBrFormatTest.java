package com.futgestorapi.billing.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class PtBrFormatTest {

    @Test
    void plainUsesCommaTwoDecimalsAndNoThousandsSeparator() {
        assertThat(PtBrFormat.plain(new BigDecimal("1410"))).isEqualTo("1410,00");
        assertThat(PtBrFormat.plain(new BigDecimal("1.005"))).isEqualTo("1,01");
        assertThat(PtBrFormat.plain(new BigDecimal("-10"))).isEqualTo("-10,00");
    }

    @Test
    void currencyUsesRealSymbolDotThousandsAndCommaDecimal() {
        assertThat(PtBrFormat.currency(new BigDecimal("1410"))).isEqualTo("R$ 1.410,00");
        assertThat(PtBrFormat.currency(new BigDecimal("0.5"))).isEqualTo("R$ 0,50");
        assertThat(PtBrFormat.currency(new BigDecimal("-10"))).isEqualTo("-R$ 10,00");
    }

    @Test
    void formatsDatesAndMonthsInBrazilianOrder() {
        assertThat(PtBrFormat.date(LocalDate.of(2027, 1, 5))).isEqualTo("05/01/2027");
        assertThat(PtBrFormat.month(YearMonth.of(2027, 1))).isEqualTo("01/2027");
    }

    @Test
    void nullBecomesEmptyText() {
        assertThat(PtBrFormat.plain(null)).isEmpty();
        assertThat(PtBrFormat.currency(null)).isEmpty();
        assertThat(PtBrFormat.date(null)).isEmpty();
        assertThat(PtBrFormat.month(null)).isEmpty();
    }
}
