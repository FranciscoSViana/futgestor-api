package com.futgestorapi.billing.domain.model;

import java.util.List;

/**
 * Resultado da leitura do CSV: linhas válidas, erros de formato e quantas linhas em branco foram ignoradas.
 */
public record OpeningBalanceCsvContent(
        List<OpeningBalanceCsvRow> rows, List<OpeningBalanceCsvError> errors, int skipped) {

    public OpeningBalanceCsvContent {
        rows = List.copyOf(rows);
        errors = List.copyOf(errors);
    }
}
