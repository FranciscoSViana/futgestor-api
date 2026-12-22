package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@code billedByKind} e {@code countByStatus} usam o nome do tipo de linha e da situação como chave.
 */
public record CollectionMonthResult(
        YearMonth month,
        BigDecimal billed,
        BigDecimal paid,
        BigDecimal outstanding,
        int chargeCount,
        int cancelledCount,
        Map<String, BigDecimal> billedByKind,
        Map<String, Integer> countByStatus) {

    public CollectionMonthResult {
        billedByKind = Collections.unmodifiableMap(new LinkedHashMap<>(billedByKind));
        countByStatus = Collections.unmodifiableMap(new LinkedHashMap<>(countByStatus));
    }
}
