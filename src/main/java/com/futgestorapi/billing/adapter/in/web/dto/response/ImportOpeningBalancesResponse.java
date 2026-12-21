package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.List;

/**
 * {@code fileSha256} deve ser reenviado como {@code expectedSha256} ao confirmar. {@code errors} vazio = arquivo válido.
 */
public record ImportOpeningBalancesResponse(
        boolean valid, boolean confirmed, String fileSha256, int rows, int skipped, int debtCount, int creditCount,
        BigDecimal totalDebt, BigDecimal totalCredit, List<ImportRowErrorResponse> errors) {
}
