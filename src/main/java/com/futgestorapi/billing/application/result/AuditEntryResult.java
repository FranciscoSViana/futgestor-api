package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;

/**
 * Um registro da trilha. {@code memberId}, {@code memberName}, {@code chargeId} e {@code amount} só vêm nas ações
 * do ledger; {@code month} só nas de fechamento.
 */
public record AuditEntryResult(
        UUID id, Instant at, String actor, String action, UUID memberId, String memberName, UUID chargeId,
        BigDecimal amount, YearMonth month, String detail) {
}
