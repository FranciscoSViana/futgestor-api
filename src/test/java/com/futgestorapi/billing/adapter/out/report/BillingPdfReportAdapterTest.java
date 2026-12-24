package com.futgestorapi.billing.adapter.out.report;

import com.futgestorapi.billing.application.result.*;
import com.futgestorapi.billing.domain.model.ChargeStatus;
import com.futgestorapi.billing.domain.model.LedgerEntryKind;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BillingPdfReportAdapterTest {

    private static final ChargeStatus STATUS = ChargeStatus.values()[0];
    private static final LocalDate ISSUED = LocalDate.of(2027, 1, 20);

    private final BillingPdfReportAdapter adapter = new BillingPdfReportAdapter();

    private static void assertIsPdf(byte[] bytes) {
        String raw = new String(bytes, StandardCharsets.ISO_8859_1);
        assertThat(raw).startsWith("%PDF-");
        assertThat(raw.trim()).endsWith("%%EOF");
        assertThat(bytes.length).isGreaterThan(800);
    }

    @Test
    void statementWithChargesAndEntriesBecomesAValidPdfEvenWithAccents() {
        UUID chargeId = UUID.randomUUID();
        MemberStatementResult statement = new MemberStatementResult(
                UUID.randomUUID(), new BigDecimal("1410.00"), new BigDecimal("40.00"), new BigDecimal("1370.00"),
                new BigDecimal("5.00"),
                List.of(new StatementChargeResult(chargeId, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10),
                        new BigDecimal("1410.00"), new BigDecimal("40.00"), new BigDecimal("1370.00"), STATUS, true)),
                List.of(new StatementEntryResult(UUID.randomUUID(), LedgerEntryKind.PAYMENT,
                        new BigDecimal("40.00"), new BigDecimal("40.00"), LocalDate.of(2027, 1, 12),
                        null, "pago em mãos, conferência ok", chargeId, null)));

        assertIsPdf(adapter.render("José d'Ávila Conceição", statement, ISSUED));
    }

    @Test
    void emptyStatementStillProducesAPdf() {
        MemberStatementResult statement = new MemberStatementResult(
                UUID.randomUUID(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                List.of(), List.of());

        assertIsPdf(adapter.render("Ana", statement, ISSUED));
    }

    @Test
    void monthWithChargesAndTotalsBecomesAValidPdfAndAnEmptyMonthToo() {
        UUID memberId = UUID.randomUUID();
        ChargeResult charge = new ChargeResult(UUID.randomUUID(), memberId, YearMonth.of(2027, 1),
                LocalDate.of(2027, 1, 10), List.of(), new BigDecimal("100.00"), new BigDecimal("50.00"),
                new BigDecimal("50.00"), STATUS, null);
        ChargeStatusTotalResult total = new ChargeStatusTotalResult(
                STATUS.name(), 1, new BigDecimal("100.00"), new BigDecimal("50.00"), new BigDecimal("50.00"));

        assertIsPdf(adapter.render(YearMonth.of(2027, 1), List.of(charge), Map.of(memberId, "Bruno Lima"),
                List.of(total), ISSUED));
        assertIsPdf(adapter.render(YearMonth.of(2027, 1), List.of(), Map.of(), List.of(), ISSUED));
    }
}
