package com.futgestorapi.shared.domain.model;

import com.futgestorapi.shared.domain.exception.InvalidPriceException;

import java.time.YearMonth;
import java.util.*;

/**
 * Valores com mês de início de vigência. O valor de um mês é o da última entrada que começou nele ou antes.
 * Imutável: cada reajuste devolve um novo histórico.
 */
public record PriceSchedule(List<Entry> entries) {

    public record Entry(YearMonth effectiveFrom, Money amount) {

        public Entry {
            Objects.requireNonNull(effectiveFrom, "effectiveFrom");
            Objects.requireNonNull(amount, "amount");
            if (amount.isNegative()) {
                throw new InvalidPriceException("O valor não pode ser negativo.");
            }
        }
    }

    public PriceSchedule {
        Objects.requireNonNull(entries, "entries");
        List<Entry> sorted = entries.stream().sorted(Comparator.comparing(Entry::effectiveFrom)).toList();
        for (int i = 1; i < sorted.size(); i++) {
            if (sorted.get(i).effectiveFrom().equals(sorted.get(i - 1).effectiveFrom())) {
                throw new InvalidPriceException("Há dois valores para o mesmo mês.");
            }
        }
        entries = sorted;
    }

    public static PriceSchedule empty() {
        return new PriceSchedule(List.of());
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public Optional<Money> priceFor(YearMonth month) {
        Objects.requireNonNull(month, "month");
        Money found = null;
        for (Entry entry : entries) {
            if (entry.effectiveFrom().isAfter(month)) {
                break;
            }
            found = entry.amount();
        }
        return Optional.ofNullable(found);
    }

    /**
     * Novo valor a partir de {@code from}. O primeiro valor pode começar em qualquer mês; os reajustes só
     * podem começar no mês atual ou depois, para nunca reescrever meses passados.
     */
    public PriceSchedule withPriceFrom(YearMonth from, Money amount, YearMonth currentMonth) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currentMonth, "currentMonth");
        if (!entries.isEmpty() && from.isBefore(currentMonth)) {
            throw new InvalidPriceException("O reajuste não pode começar em um mês passado.");
        }
        List<Entry> updated = new ArrayList<>(
                entries.stream().filter(entry -> !entry.effectiveFrom().equals(from)).toList());
        updated.add(new Entry(from, amount));
        return new PriceSchedule(updated);
    }

    /**
     * Reajuste "dali para frente": o novo valor vale a partir de {@code from} e substitui qualquer valor
     * que começava nesse mês ou depois. Meses anteriores ficam intactos.
     */
    public PriceSchedule withPriceFromOnwards(YearMonth from, Money amount, YearMonth currentMonth) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currentMonth, "currentMonth");
        if (!entries.isEmpty() && from.isBefore(currentMonth)) {
            throw new InvalidPriceException("O reajuste não pode começar em um mês passado.");
        }
        List<Entry> kept = new ArrayList<>(
                entries.stream().filter(entry -> entry.effectiveFrom().isBefore(from)).toList());
        kept.add(new Entry(from, amount));
        return new PriceSchedule(kept);
    }
}
