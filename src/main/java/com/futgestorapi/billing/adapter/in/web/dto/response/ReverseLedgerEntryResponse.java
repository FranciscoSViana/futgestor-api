package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Dados da cobrança só vêm preenchidos quando o lançamento estornado era de uma cobrança.
 */
public record ReverseLedgerEntryResponse(
        UUID reversalId, UUID reversedEntryId, UUID memberId, BigDecimal amount,
        UUID chargeId, String chargeStatus, BigDecimal chargeOutstanding) {
}
