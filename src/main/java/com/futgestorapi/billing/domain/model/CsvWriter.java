package com.futgestorapi.billing.domain.model;

import java.util.List;

/**
 * Escreve CSV no formato Excel pt-BR: separador ";" e quebra de linha CRLF. Uma linha vazia é uma lista vazia.
 * Texto digitado por pessoas deve passar por {@link #safeText(String)} para o Excel não executá-lo como fórmula;
 * números (que podem começar com "-") não passam por ele.
 */
public final class CsvWriter {

    private static final String SEPARATOR = ";";
    private static final String EOL = "\r\n";
    private static final String FORMULA_TRIGGERS = "=+-@\t\r";

    private CsvWriter() {
    }

    public static String write(List<List<String>> rows) {
        StringBuilder csv = new StringBuilder();
        for (List<String> row : rows) {
            boolean first = true;
            for (String value : row) {
                if (!first) {
                    csv.append(SEPARATOR);
                }
                csv.append(cell(value));
                first = false;
            }
            csv.append(EOL);
        }
        return csv.toString();
    }

    public static String safeText(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        return FORMULA_TRIGGERS.indexOf(raw.charAt(0)) >= 0 ? "'" + raw : raw;
    }

    private static String cell(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(SEPARATOR) || value.contains("\"") || value.contains("\n")
                || value.contains("\r");
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }
}
