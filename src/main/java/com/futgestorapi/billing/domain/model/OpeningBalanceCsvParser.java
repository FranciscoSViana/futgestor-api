package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Lê o CSV de saldos iniciais (Excel pt-BR): separador ";", cabeçalho "id;nome;tipo;valor;observacao" e vírgula
 * decimal. Só verifica o formato; regras de negócio (membro do grupo, saldo já lançado) ficam no serviço.
 */
public final class OpeningBalanceCsvParser {

    public static final int MAX_ROWS = 1000;
    public static final int NOTE_MAX = 120;

    private static final List<String> HEADER = List.of("id", "nome", "tipo", "valor", "observacao");

    private OpeningBalanceCsvParser() {
    }

    public static OpeningBalanceCsvContent parse(String text) {
        List<OpeningBalanceCsvRow> rows = new ArrayList<>();
        List<OpeningBalanceCsvError> errors = new ArrayList<>();
        int skipped = 0;
        boolean headerSeen = false;
        int dataLines = 0;

        String[] lines = text.split("\\R", -1);
        for (int index = 0; index < lines.length; index++) {
            int number = index + 1;
            if (lines[index].isBlank()) {
                continue;
            }
            List<String> fields = splitFields(lines[index]);
            if (!headerSeen) {
                headerSeen = true;
                if (fields == null || !isHeader(fields)) {
                    errors.add(new OpeningBalanceCsvError(number, "CSV_INVALID_HEADER",
                            "Cabeçalho inválido. Use: id;nome;tipo;valor;observacao"));
                    return new OpeningBalanceCsvContent(rows, errors, skipped);
                }
                continue;
            }
            dataLines++;
            if (dataLines > MAX_ROWS) {
                errors.add(new OpeningBalanceCsvError(number, "CSV_TOO_MANY_ROWS",
                        "O arquivo aceita no máximo " + MAX_ROWS + " linhas."));
                break;
            }
            if (fields == null) {
                errors.add(new OpeningBalanceCsvError(number, "CSV_MALFORMED_LINE", "Aspas sem fechamento."));
                continue;
            }
            if (fields.size() != HEADER.size()) {
                errors.add(new OpeningBalanceCsvError(number, "CSV_WRONG_COLUMN_COUNT",
                        "A linha deve ter " + HEADER.size() + " colunas separadas por ponto e vírgula."));
                continue;
            }
            if (parseRow(number, fields, rows, errors)) {
                skipped++;
            }
        }
        if (!headerSeen) {
            errors.add(new OpeningBalanceCsvError(1, "CSV_INVALID_HEADER", "O arquivo está vazio ou sem cabeçalho."));
        }
        return new OpeningBalanceCsvContent(rows, errors, skipped);
    }

    /**
     * @return true quando a linha foi ignorada por não ter tipo nem valor.
     */
    private static boolean parseRow(
            int line, List<String> fields, List<OpeningBalanceCsvRow> rows, List<OpeningBalanceCsvError> errors) {
        String id = fields.get(0).trim();
        String type = fields.get(2).trim();
        String amount = fields.get(3).trim();
        String note = fields.get(4).trim();
        if (type.isEmpty() && amount.isEmpty()) {
            return true;
        }

        List<OpeningBalanceCsvError> rowErrors = new ArrayList<>();
        UUID memberId = null;
        try {
            memberId = UUID.fromString(id);
        } catch (IllegalArgumentException exception) {
            rowErrors.add(new OpeningBalanceCsvError(line, "CSV_INVALID_MEMBER_ID", "ID do membro inválido."));
        }
        OpeningBalanceType balanceType = parseType(type);
        if (balanceType == null) {
            rowErrors.add(new OpeningBalanceCsvError(line, "CSV_INVALID_TYPE", "Tipo inválido. Use DIVIDA ou CREDITO."));
        }
        BigDecimal value = null;
        try {
            value = parseAmount(amount);
        } catch (IllegalArgumentException exception) {
            rowErrors.add(new OpeningBalanceCsvError(line, "CSV_INVALID_AMOUNT", exception.getMessage()));
        }
        if (note.length() > NOTE_MAX) {
            rowErrors.add(new OpeningBalanceCsvError(line, "CSV_NOTE_TOO_LONG",
                    "A observação aceita no máximo " + NOTE_MAX + " caracteres."));
        }

        if (rowErrors.isEmpty()) {
            rows.add(new OpeningBalanceCsvRow(line, memberId, balanceType, value, note.isEmpty() ? null : note));
        } else {
            errors.addAll(rowErrors);
        }
        return false;
    }

    private static OpeningBalanceType parseType(String raw) {
        return switch (stripAccents(raw).toUpperCase(Locale.ROOT)) {
            case "DIVIDA", "DEBT" -> OpeningBalanceType.DEBT;
            case "CREDITO", "CREDIT" -> OpeningBalanceType.CREDIT;
            default -> null;
        };
    }

    private static BigDecimal parseAmount(String raw) {
        String value = raw.replace("R$", "").replace(" ", "").replace("\u00A0", "");
        if (value.isEmpty()) {
            throw new IllegalArgumentException("O valor é obrigatório.");
        }
        String normalized;
        if (value.contains(",")) {
            if (value.indexOf(',') != value.lastIndexOf(',')) {
                throw new IllegalArgumentException("Valor inválido. Use uma única vírgula decimal, ex.: 150,50.");
            }
            normalized = value.replace(".", "").replace(",", ".");
        } else if (value.contains(".")) {
            throw new IllegalArgumentException("Use vírgula como separador decimal, ex.: 150,50.");
        } else {
            normalized = value;
        }
        if (!normalized.matches("\\d+(\\.\\d{1,2})?")) {
            throw new IllegalArgumentException("Valor inválido. Use números positivos com até duas casas, ex.: 150,50.");
        }
        try {
            return LedgerEntry.normalize(new BigDecimal(normalized));
        } catch (BusinessRuleException exception) {
            throw new IllegalArgumentException("O valor deve ser maior que zero e dentro do limite.");
        }
    }

    private static boolean isHeader(List<String> fields) {
        if (fields.size() != HEADER.size()) {
            return false;
        }
        for (int index = 0; index < HEADER.size(); index++) {
            String name = stripAccents(fields.get(index).replace("\uFEFF", "").trim()).toLowerCase(Locale.ROOT);
            if (!name.equals(HEADER.get(index))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Divide uma linha em campos por ";", respeitando aspas (aspas duplas dentro do campo vêm dobradas).
     * Devolve nulo se as aspas não fecham.
     */
    private static List<String> splitFields(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if (inQuotes) {
                if (character == '"') {
                    if (index + 1 < line.length() && line.charAt(index + 1) == '"') {
                        current.append('"');
                        index++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(character);
                }
            } else if (character == '"') {
                inQuotes = true;
            } else if (character == ';') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }
        if (inQuotes) {
            return null;
        }
        fields.add(current.toString());
        return fields;
    }

    private static String stripAccents(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
