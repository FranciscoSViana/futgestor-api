package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * {@code created}: cobranças novas. {@code alreadyIssued}: membros que já tinham cobrança no mês e foram mantidos.
 */
public record GenerateMonthChargesResult(YearMonth month, int created, int alreadyIssued, BigDecimal totalCreated) {
}
