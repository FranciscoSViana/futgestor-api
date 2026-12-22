package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * {@code month} no formato "AAAA-MM", só nas ações de fechamento.
 */
public record AuditEntryResponse(
        UUID id, Instant at, String actor, String action, UUID memberId, String memberName, UUID chargeId,
        BigDecimal amount, String month, String detail) {
}
