package com.futgestorapi.billing.domain.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Arrecadação de um mês: o que foi cobrado, o que já foi pago e o que falta, sem contar cobranças canceladas.
 * {@code countByStatus} conta todas as cobranças, inclusive as canceladas.
 */
public record MonthCollection(
        YearMonth month,
        BigDecimal billed,
        BigDecimal paid,
        BigDecimal outstanding,
        int chargeCount,
        int cancelledCount,
        Map<ChargeKind, BigDecimal> billedByKind,
        Map<ChargeStatus, Integer> countByStatus) {

    public MonthCollection {
        billedByKind = Collections.unmodifiableMap(new EnumMap<>(billedByKind));
        countByStatus = Collections.unmodifiableMap(new EnumMap<>(countByStatus));
    }
}
