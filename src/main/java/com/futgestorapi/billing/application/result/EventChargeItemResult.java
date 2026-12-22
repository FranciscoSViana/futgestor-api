package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Cobrança de um membro num evento. {@code status} é o nome da situação (OPEN, PARTIALLY_PAID, PAID).
 */
public record EventChargeItemResult(
        UUID memberId, BigDecimal total, BigDecimal paid, BigDecimal outstanding, String status) {
}
