package com.futgestorapi.billing.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Escolhe quem deve ser lembrado numa data. Cobrança cancelada ou quitada nunca entra.
 */
public final class ReminderPlanner {

    private ReminderPlanner() {
    }

    /**
     * Cobranças cujo vencimento está a um dos dias configurados da data (dias depois do vencimento = data - vencimento).
     */
    public static List<MemberReminder> plan(List<Charge> charges, LocalDate asOf, ReminderOffsets offsets) {
        return group(charges, charge -> offsets.contains(ChronoUnit.DAYS.between(charge.dueDate(), asOf)));
    }

    /**
     * Todas as cobranças vencidas antes da data.
     */
    public static List<MemberReminder> planAllOverdue(List<Charge> charges, LocalDate asOf) {
        return group(charges, charge -> charge.dueDate().isBefore(asOf));
    }

    private static List<MemberReminder> group(List<Charge> charges, Predicate<Charge> selected) {
        Map<UUID, List<Charge>> byMember = charges.stream()
                .filter(charge -> !charge.cancelled() && charge.outstanding().signum() > 0 && selected.test(charge))
                .collect(Collectors.groupingBy(Charge::memberId));
        return byMember.entrySet().stream()
                .map(entry -> new MemberReminder(
                        entry.getKey(),
                        entry.getValue().size(),
                        entry.getValue().stream().map(Charge::outstanding).reduce(BigDecimal.ZERO, BigDecimal::add),
                        entry.getValue().stream().map(Charge::dueDate).min(Comparator.naturalOrder()).orElseThrow()))
                .toList();
    }
}
