package com.futgestorapi.event.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

/**
 * Rateio do custo do evento: cada participante paga custo × peso ÷ soma dos pesos, em centavos. A sobra de
 * centavos vai para quem tem a maior fração; no empate, para o primeiro da lista. A soma das partes é sempre
 * igual ao custo. Peso 0 é isento. Parte de zero centavo não gera cobrança.
 */
public final class EventSplit {

    private EventSplit() {
    }

    public static List<EventShare> split(BigDecimal totalCost, List<EventParticipant> participants) {
        long totalCents = totalCost.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
        if (totalCents <= 0) {
            throw new BusinessRuleException("EVENT_COST_REQUIRED", "Informe o custo total do evento para ratear");
        }
        List<EventParticipant> paying = participants.stream().filter(p -> p.weight().signum() > 0).toList();
        if (paying.isEmpty()) {
            throw new BusinessRuleException("EVENT_NO_PAYING_PARTICIPANTS",
                    "Nenhum participante com peso maior que zero para dividir o custo");
        }

        int size = paying.size();
        long[] units = paying.stream()
                .mapToLong(p -> p.weight().movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact())
                .toArray();
        long sumUnits = LongStream.of(units).sum();

        long[] cents = new long[size];
        long[] remainder = new long[size];
        long assigned = 0;
        for (int i = 0; i < size; i++) {
            long product = totalCents * units[i];
            cents[i] = product / sumUnits;
            remainder[i] = product % sumUnits;
            assigned += cents[i];
        }

        int leftover = (int) (totalCents - assigned);
        Integer[] order = IntStream.range(0, size).boxed()
                .sorted(Comparator.<Integer>comparingLong(i -> remainder[i]).reversed().thenComparingInt(i -> i))
                .toArray(Integer[]::new);
        for (int k = 0; k < leftover; k++) {
            cents[order[k]]++;
        }

        List<EventShare> shares = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            if (cents[i] > 0) {
                shares.add(new EventShare(paying.get(i).memberId(), BigDecimal.valueOf(cents[i], 2)));
            }
        }
        return List.copyOf(shares);
    }
}
