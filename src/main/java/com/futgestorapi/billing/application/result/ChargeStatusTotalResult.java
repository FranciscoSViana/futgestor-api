package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;

/**
 * Soma das cobranças do mês que estão em uma mesma situação.
 */
public record ChargeStatusTotalResult(
        String status, int count, BigDecimal total, BigDecimal paid, BigDecimal outstanding) {
}
