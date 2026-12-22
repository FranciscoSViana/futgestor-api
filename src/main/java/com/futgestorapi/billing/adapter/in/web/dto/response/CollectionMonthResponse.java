package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.Map;

/**
 * {@code month} no formato "AAAA-MM".
 */
public record CollectionMonthResponse(
        String month,
        BigDecimal billed,
        BigDecimal paid,
        BigDecimal outstanding,
        int chargeCount,
        int cancelledCount,
        Map<String, BigDecimal> billedByKind,
        Map<String, Integer> countByStatus) {
}
