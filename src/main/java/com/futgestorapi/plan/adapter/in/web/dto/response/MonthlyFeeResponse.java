package com.futgestorapi.plan.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.List;

/**
 * {@code currentFee} é nulo enquanto não há mensalidade vigente.
 */
public record MonthlyFeeResponse(BigDecimal currentFee, List<MonthlyFeePriceResponse> history) {
}
