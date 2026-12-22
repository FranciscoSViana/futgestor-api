package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Dias de lembrete em relação ao vencimento: negativo = antes, 0 = no dia, positivo = depois.
 * Ordenados e sem repetição. No máximo 6 valores, de -30 a 60.
 */
public record ReminderOffsets(List<Integer> values) {

    public static final int MIN = -30;
    public static final int MAX = 60;
    public static final int MAX_COUNT = 6;
    public static final ReminderOffsets DEFAULT = new ReminderOffsets(List.of(-3, 0, 5));

    public ReminderOffsets {
        if (values == null || values.isEmpty() || values.size() > MAX_COUNT) {
            throw invalid("Informe de 1 a " + MAX_COUNT + " dias de lembrete.");
        }
        for (Integer value : values) {
            if (value == null || value < MIN || value > MAX) {
                throw invalid("Cada dia de lembrete deve ficar entre " + MIN + " e " + MAX + ".");
            }
        }
        values = values.stream().distinct().sorted().toList();
    }

    public static ReminderOffsets parse(String csv) {
        if (csv == null || csv.isBlank()) {
            throw invalid("Informe os dias de lembrete.");
        }
        try {
            return new ReminderOffsets(java.util.Arrays.stream(csv.split(","))
                    .map(part -> Integer.valueOf(part.trim()))
                    .toList());
        } catch (NumberFormatException exception) {
            throw invalid("Os dias de lembrete devem ser números separados por vírgula.");
        }
    }

    public boolean contains(long daysAfterDue) {
        return values.contains((int) daysAfterDue);
    }

    public String toCsv() {
        return values.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private static BusinessRuleException invalid(String message) {
        return new BusinessRuleException("NOTIFICATION_OFFSETS_INVALID", message);
    }
}
