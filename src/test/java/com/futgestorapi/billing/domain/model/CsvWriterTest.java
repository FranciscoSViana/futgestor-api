package com.futgestorapi.billing.domain.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CsvWriterTest {

    @Test
    void writesRowsWithSemicolonAndWindowsLineEndings() {
        assertThat(CsvWriter.write(List.of(List.of("a", "b"), List.of("c", "")))).isEqualTo("a;b\r\nc;\r\n");
    }

    @Test
    void quotesCellsWithSeparatorsQuotesOrLineBreaksAndKeepsEmptyRows() {
        String csv = CsvWriter.write(List.of(List.of("x;y", "diz \"oi\"", "l1\nl2"), List.of()));

        assertThat(csv).isEqualTo("\"x;y\";\"diz \"\"oi\"\"\";\"l1\nl2\"\r\n\r\n");
    }

    @Test
    void safeTextNeutralizesFormulasButLeavesNormalTextAndNumbersAlone() {
        assertThat(CsvWriter.safeText("=SOMA(A1)")).isEqualTo("'=SOMA(A1)");
        assertThat(CsvWriter.safeText("@alguem")).isEqualTo("'@alguem");
        assertThat(CsvWriter.safeText("Ana")).isEqualTo("Ana");
        assertThat(CsvWriter.safeText(null)).isEmpty();
        assertThat(CsvWriter.write(List.of(List.of("-10,00")))).isEqualTo("-10,00\r\n");
    }
}
