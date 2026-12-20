package com.futgestorapi.venue.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.domain.model.PriceSchedule;
import com.futgestorapi.venue.domain.exception.InvalidVenueDataException;
import com.futgestorapi.venue.domain.exception.InvalidVenueStateException;

import java.time.YearMonth;
import java.util.Objects;
import java.util.Optional;

/**
 * Quadra onde o grupo joga, com o valor mensal da locação e seu histórico de reajustes.
 */
public record Venue(VenueId id, GroupId groupId, String name, boolean active, PriceSchedule rent) {

    public static final int NAME_MAX = 80;

    public Venue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(rent, "rent");
        name = normalizeName(name);
    }

    public static Venue create(GroupId groupId, String name, Money monthlyRent, YearMonth effectiveFrom) {
        requirePositive(monthlyRent);
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        return new Venue(VenueId.newId(), groupId, name, true,
                PriceSchedule.empty().withPriceFrom(effectiveFrom, monthlyRent, effectiveFrom));
    }

    public Venue rename(String newName) {
        requireActive();
        return new Venue(id, groupId, newName, active, rent);
    }

    public Venue changeRent(YearMonth from, Money amount, YearMonth currentMonth) {
        requireActive();
        requirePositive(amount);
        return new Venue(id, groupId, name, active, rent.withPriceFromOnwards(from, amount, currentMonth));
    }

    public Venue deactivate() {
        if (!active) {
            throw new InvalidVenueStateException("A quadra já está inativa.");
        }
        return new Venue(id, groupId, name, false, rent);
    }

    public Venue reactivate() {
        if (active) {
            throw new InvalidVenueStateException("A quadra já está ativa.");
        }
        return new Venue(id, groupId, name, true, rent);
    }

    public Optional<Money> rentFor(YearMonth month) {
        return rent.priceFor(month);
    }

    private void requireActive() {
        if (!active) {
            throw new InvalidVenueStateException("Quadra inativa não pode ser alterada. Reative-a antes.");
        }
    }

    private static void requirePositive(Money amount) {
        if (amount == null || !amount.isPositive()) {
            throw new InvalidVenueDataException("O valor da locação deve ser maior que zero.");
        }
    }

    private static String normalizeName(String raw) {
        if (raw == null) {
            throw new InvalidVenueDataException("Nome da quadra é obrigatório.");
        }
        String name = raw.trim().replaceAll("\\s+", " ");
        if (name.length() < 2 || name.length() > NAME_MAX) {
            throw new InvalidVenueDataException("Nome da quadra deve ter entre 2 e " + NAME_MAX + " caracteres.");
        }
        return name;
    }
}
