package com.futgestorapi.plan.application.result;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Um valor de mensalidade e o mês a partir do qual ele vale.
 */
public record MonthlyFeePriceResult(YearMonth effectiveFrom, BigDecimal amount) {
}
