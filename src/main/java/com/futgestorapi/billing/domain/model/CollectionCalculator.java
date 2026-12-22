package com.futgestorapi.billing.domain.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Soma as cobranças de um mês. Todos os tipos de linha e todas as situações aparecem, com zero quando não há.
 */
public final class CollectionCalculator {

    private CollectionCalculator() {
    }

    public static MonthCollection summarize(YearMonth month, List<Charge> charges) {
        Map<ChargeKind, BigDecimal> byKind = new EnumMap<>(ChargeKind.class);
        for (ChargeKind kind : ChargeKind.values()) {
            byKind.put(kind, BigDecimal.ZERO.setScale(2));
        }
        Map<ChargeStatus, Integer> byStatus = new EnumMap<>(ChargeStatus.class);
        for (ChargeStatus status : ChargeStatus.values()) {
            byStatus.put(status, 0);
        }

        BigDecimal billed = BigDecimal.ZERO.setScale(2);
        BigDecimal paid = BigDecimal.ZERO.setScale(2);
        BigDecimal outstanding = BigDecimal.ZERO.setScale(2);
        int active = 0;
        int cancelled = 0;

        for (Charge charge : charges) {
            byStatus.merge(charge.status(), 1, Integer::sum);
            if (charge.cancelled()) {
                cancelled++;
                continue;
            }
            active++;
            billed = billed.add(charge.total());
            paid = paid.add(charge.paidAmount());
            outstanding = outstanding.add(charge.outstanding());
            for (ChargeLine line : charge.lines()) {
                byKind.merge(line.kind(), line.amount(), BigDecimal::add);
            }
        }
        return new MonthCollection(month, billed, paid, outstanding, active, cancelled, byKind, byStatus);
    }
}
