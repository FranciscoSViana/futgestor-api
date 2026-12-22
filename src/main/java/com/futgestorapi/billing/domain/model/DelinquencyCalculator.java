package com.futgestorapi.billing.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Agrupa por membro as cobranças vencidas e ainda não quitadas. Cancelada não conta, e cobrança que vence na
 * própria data de referência ainda não está atrasada. Do mais atrasado para o menos, e em empate do maior valor.
 */
public final class DelinquencyCalculator {

    private DelinquencyCalculator() {
    }

    public static List<MemberDebt> calculate(List<Charge> charges, LocalDate asOf) {
        Map<UUID, List<Charge>> byMember = charges.stream()
                .filter(charge -> !charge.cancelled()
                        && charge.dueDate().isBefore(asOf)
                        && charge.outstanding().signum() > 0)
                .collect(Collectors.groupingBy(Charge::memberId));

        return byMember.entrySet().stream()
                .map(entry -> {
                    List<Charge> overdue = entry.getValue();
                    BigDecimal outstanding = overdue.stream()
                            .map(Charge::outstanding)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    LocalDate oldest = overdue.stream()
                            .map(Charge::dueDate)
                            .min(Comparator.naturalOrder())
                            .orElseThrow();
                    return new MemberDebt(
                            entry.getKey(), overdue.size(), outstanding, oldest, ChronoUnit.DAYS.between(oldest, asOf));
                })
                .sorted(Comparator.<MemberDebt>comparingLong(MemberDebt::daysLate).reversed()
                        .thenComparing(MemberDebt::outstanding, Comparator.reverseOrder()))
                .toList();
    }
}
