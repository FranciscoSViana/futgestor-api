package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.model.MemberName;

import java.util.List;

/**
 * Monta o texto do modelo de saldo inicial (formato Excel pt-BR: ";" e quebra de linha CRLF), uma linha por membro
 * com tipo, valor e observação em branco. É o formato que o {@link OpeningBalanceCsvParser} lê de volta.
 */
public final class OpeningBalanceCsvTemplate {

    public static final String HEADER = "id;nome;tipo;valor;observacao";

    private static final String EOL = "\r\n";
    private static final String FORMULA_TRIGGERS = "=+-@\t\r";

    private OpeningBalanceCsvTemplate() {
    }

    public static String render(List<MemberName> members) {
        StringBuilder csv = new StringBuilder(HEADER).append(EOL);
        for (MemberName member : members) {
            csv.append(member.memberId()).append(';').append(cell(member.fullName())).append(";;;").append(EOL);
        }
        return csv.toString();
    }

    /**
     * Escapa o nome para CSV e neutraliza "injeção de fórmula" do Excel (nome começando com = + - @). O parser
     * ignora a coluna do nome, então o apóstrofo não afeta a importação.
     */
    private static String cell(String raw) {
        String value = raw;
        if (!value.isEmpty() && FORMULA_TRIGGERS.indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }
        boolean needsQuotes = value.contains(";") || value.contains("\"") || value.contains("\n")
                || value.contains("\r");
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }
}
