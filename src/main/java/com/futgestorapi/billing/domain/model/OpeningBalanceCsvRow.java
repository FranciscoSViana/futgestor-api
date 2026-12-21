package com.futgestorapi.billing.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public record OpeningBalanceCsvRow(
        int line, UUID memberId, OpeningBalanceType type, BigDecimal amount, String note) {
}
