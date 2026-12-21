package com.futgestorapi.billing.domain.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OpeningBalanceCsvParserTest {

    private static final String HEADER = "id;nome;tipo;valor;observacao";

    private final UUID id = UUID.randomUUID();

    private static OpeningBalanceCsvContent parse(String... lines) {
        return OpeningBalanceCsvParser.parse(String.join("\n", lines));
    }

    private String row(String type, String amount) {
        return id + ";Fulano;" + type + ";" + amount + ";";
    }

    @Test
    void readsDebtAndCreditInPortugueseAndEnglishIgnoringCaseAndAccents() {
        OpeningBalanceCsvContent content = parse(HEADER,
                row("DIVIDA", "10,00"), row("dívida", "10,00"), row("Credito", "5,00"), row("CREDIT", "5,00"),
                row("debt", "1,00"));

        assertThat(content.errors()).isEmpty();
        assertThat(content.rows()).extracting(OpeningBalanceCsvRow::type).containsExactly(
                OpeningBalanceType.DEBT, OpeningBalanceType.DEBT, OpeningBalanceType.CREDIT,
                OpeningBalanceType.CREDIT, OpeningBalanceType.DEBT);
    }

    @Test
    void readsBrazilianAmountFormats() {
        OpeningBalanceCsvContent content = parse(HEADER,
                row("DIVIDA", "150,50"), row("DIVIDA", "1.500,50"), row("DIVIDA", "R$ 80,00"), row("DIVIDA", "70"));

        assertThat(content.errors()).isEmpty();
        assertThat(content.rows()).extracting(OpeningBalanceCsvRow::amount).satisfiesExactly(
                amount -> assertThat(amount).isEqualByComparingTo("150.50"),
                amount -> assertThat(amount).isEqualByComparingTo("1500.50"),
                amount -> assertThat(amount).isEqualByComparingTo("80.00"),
                amount -> assertThat(amount).isEqualByComparingTo("70.00"));
    }

    @Test
    void rejectsDotDecimalExtraDecimalsZeroNegativeAndText() {
        OpeningBalanceCsvContent content = parse(HEADER,
                row("DIVIDA", "150.50"), row("DIVIDA", "10,001"), row("DIVIDA", "0"), row("DIVIDA", "-5"),
                row("DIVIDA", "abc"));

        assertThat(content.rows()).isEmpty();
        assertThat(content.errors()).hasSize(5).allSatisfy(error -> assertThat(error.code()).isEqualTo("CSV_INVALID_AMOUNT"));
        assertThat(content.errors()).extracting(OpeningBalanceCsvError::line).containsExactly(2, 3, 4, 5, 6);
    }

    @Test
    void rowsWithoutTypeAndAmountAreSkipped() {
        OpeningBalanceCsvContent content = parse(HEADER, id + ";Fulano;;;", ";;;;", row("CREDITO", "5,00"));

        assertThat(content.errors()).isEmpty();
        assertThat(content.rows()).hasSize(1);
        assertThat(content.skipped()).isEqualTo(2);
    }

    @Test
    void headerAcceptsAccentsAndByteOrderMark() {
        OpeningBalanceCsvContent content = parse("\uFEFFid;nome;tipo;valor;observação", row("DIVIDA", "10,00"));

        assertThat(content.errors()).isEmpty();
        assertThat(content.rows()).hasSize(1);
    }

    @Test
    void invalidHeaderStopsTheReading() {
        OpeningBalanceCsvContent content = parse("membro;valor", row("DIVIDA", "10,00"));

        assertThat(content.rows()).isEmpty();
        assertThat(content.errors()).singleElement().satisfies(error -> {
            assertThat(error.code()).isEqualTo("CSV_INVALID_HEADER");
            assertThat(error.line()).isEqualTo(1);
        });
    }

    @Test
    void emptyTextHasNoHeader() {
        assertThat(OpeningBalanceCsvParser.parse("  \n ").errors())
                .singleElement().satisfies(error -> assertThat(error.code()).isEqualTo("CSV_INVALID_HEADER"));
    }

    @Test
    void wrongColumnCountIsReported() {
        OpeningBalanceCsvContent content = parse(HEADER, id + ";Fulano;DIVIDA;10,00");

        assertThat(content.errors()).singleElement()
                .satisfies(error -> assertThat(error.code()).isEqualTo("CSV_WRONG_COLUMN_COUNT"));
    }

    @Test
    void oneRowCanReportSeveralErrors() {
        OpeningBalanceCsvContent content = parse(HEADER, "nao-e-uuid;Fulano;XYZ;abc;");

        assertThat(content.errors()).extracting(OpeningBalanceCsvError::code)
                .containsExactly("CSV_INVALID_MEMBER_ID", "CSV_INVALID_TYPE", "CSV_INVALID_AMOUNT");
    }

    @Test
    void quotedFieldsKeepSemicolonsAndDoubledQuotes() {
        OpeningBalanceCsvContent content = parse(HEADER,
                id + ";\"Fulano; Jr\";DIVIDA;10,00;\"obs; com \"\"aspas\"\"\"");

        assertThat(content.errors()).isEmpty();
        assertThat(content.rows()).singleElement()
                .satisfies(row -> assertThat(row.note()).isEqualTo("obs; com \"aspas\""));
    }

    @Test
    void unclosedQuoteIsReported() {
        OpeningBalanceCsvContent content = parse(HEADER, id + ";\"Fulano;DIVIDA;10,00;");

        assertThat(content.errors()).singleElement()
                .satisfies(error -> assertThat(error.code()).isEqualTo("CSV_MALFORMED_LINE"));
    }

    @Test
    void noteLongerThanTheLimitIsRejected() {
        OpeningBalanceCsvContent content = parse(HEADER, id + ";Fulano;DIVIDA;10,00;" + "x".repeat(121));

        assertThat(content.errors()).singleElement()
                .satisfies(error -> assertThat(error.code()).isEqualTo("CSV_NOTE_TOO_LONG"));
    }

    @Test
    void lineNumbersCountBlankLinesAndWindowsLineEndings() {
        OpeningBalanceCsvContent content = OpeningBalanceCsvParser.parse(
                HEADER + "\r\n\r\n" + id + ";Fulano;XYZ;10,00;\r\n");

        assertThat(content.errors()).singleElement().satisfies(error -> {
            assertThat(error.code()).isEqualTo("CSV_INVALID_TYPE");
            assertThat(error.line()).isEqualTo(3);
        });
    }
}
