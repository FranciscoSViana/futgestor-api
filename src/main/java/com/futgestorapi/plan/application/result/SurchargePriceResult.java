package com.futgestorapi.plan.application.result;

import java.math.BigDecimal;
import java.time.YearMonth;

public record SurchargePriceResult(YearMonth effectiveFrom, BigDecimal amount) {
}
