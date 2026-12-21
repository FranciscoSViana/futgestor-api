package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Totais consideram só cobranças não canceladas. {@code creditBalance} é o que o membro tem a favor,
 * fora das cobranças.
 */
public record MemberStatementResult(
        UUID memberId, BigDecimal totalCharged, BigDecimal totalPaid, BigDecimal totalOutstanding,
        BigDecimal creditBalance, List<StatementChargeResult> charges, List<StatementEntryResult> entries) {
}
