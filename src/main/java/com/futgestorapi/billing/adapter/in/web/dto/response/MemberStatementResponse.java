package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Totais consideram só cobranças não canceladas. {@code creditBalance} é o que o membro tem a favor.
 */
public record MemberStatementResponse(
        UUID memberId, BigDecimal totalCharged, BigDecimal totalPaid, BigDecimal totalOutstanding,
        BigDecimal creditBalance, List<StatementChargeResponse> charges, List<StatementEntryResponse> entries) {
}
