package com.futgestorapi.plan.domain.model;

import com.futgestorapi.plan.domain.exception.InvalidPlanDataException;
import com.futgestorapi.plan.domain.exception.InvalidPlanStateException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.domain.model.PriceSchedule;

import java.time.YearMonth;
import java.util.*;

/**
 * Valor extra cobrado de todos os membros (ex.: churrasco). Pode valer só em um mês ou se repetir até o gestor
 * inativar. O gestor pode isentar membros específicos. {@code inactiveFrom} é o primeiro mês em que deixa de valer.
 */
public record Surcharge(
        SurchargeId id,
        GroupId groupId,
        String name,
        boolean recurring,
        YearMonth firstMonth,
        YearMonth inactiveFrom,
        PriceSchedule amount,
        Set<UUID> exemptMembers) {

    public static final int NAME_MAX = 60;

    public Surcharge {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(firstMonth, "firstMonth");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(exemptMembers, "exemptMembers");
        name = normalizeName(name);
        exemptMembers = Set.copyOf(exemptMembers);
    }

    public static Surcharge create(
            GroupId groupId, String name, Money amount, YearMonth firstMonth, boolean recurring) {
        requirePositive(amount);
        Objects.requireNonNull(firstMonth, "firstMonth");
        return new Surcharge(SurchargeId.newId(), groupId, name, recurring, firstMonth, null,
                PriceSchedule.empty().withPriceFrom(firstMonth, amount, firstMonth), Set.of());
    }

    public boolean deactivated() {
        return inactiveFrom != null;
    }

    public boolean appliesTo(YearMonth month) {
        if (month.isBefore(firstMonth)) {
            return false;
        }
        if (!recurring && !month.equals(firstMonth)) {
            return false;
        }
        return inactiveFrom == null || month.isBefore(inactiveFrom);
    }

    /**
     * Quanto este membro paga neste mês; vazio se o acréscimo não vale no mês ou se ele está isento.
     */
    public Optional<Money> chargeFor(YearMonth month, UUID memberId) {
        if (!appliesTo(month) || exemptMembers.contains(memberId)) {
            return Optional.empty();
        }
        return amount.priceFor(month);
    }

    public Surcharge adjustAmount(YearMonth from, Money newAmount, YearMonth currentMonth) {
        requireNotDeactivated();
        requirePositive(newAmount);
        return new Surcharge(id, groupId, name, recurring, firstMonth, inactiveFrom,
                amount.withPriceFromOnwards(from, newAmount, currentMonth), exemptMembers);
    }

    public Surcharge deactivateFrom(YearMonth month, YearMonth currentMonth) {
        requireNotDeactivated();
        Objects.requireNonNull(month, "month");
        if (month.isBefore(currentMonth)) {
            throw new InvalidPlanDataException("O acréscimo não pode ser inativado em um mês passado.");
        }
        return new Surcharge(id, groupId, name, recurring, firstMonth, month, amount, exemptMembers);
    }

    public Surcharge exempt(UUID memberId) {
        requireNotDeactivated();
        Objects.requireNonNull(memberId, "memberId");
        Set<UUID> next = new HashSet<>(exemptMembers);
        next.add(memberId);
        return new Surcharge(id, groupId, name, recurring, firstMonth, inactiveFrom, amount, next);
    }

    public Surcharge removeExemption(UUID memberId) {
        Set<UUID> next = new HashSet<>(exemptMembers);
        next.remove(memberId);
        return new Surcharge(id, groupId, name, recurring, firstMonth, inactiveFrom, amount, next);
    }

    public Surcharge rename(String newName) {
        return new Surcharge(id, groupId, newName, recurring, firstMonth, inactiveFrom, amount, exemptMembers);
    }

    private void requireNotDeactivated() {
        if (deactivated()) {
            throw new InvalidPlanStateException("O acréscimo está inativado. Crie um novo.");
        }
    }

    private static void requirePositive(Money value) {
        if (value == null || !value.isPositive()) {
            throw new InvalidPlanDataException("O valor do acréscimo deve ser maior que zero.");
        }
    }

    private static String normalizeName(String raw) {
        if (raw == null) {
            throw new InvalidPlanDataException("Nome do acréscimo é obrigatório.");
        }
        String name = raw.trim().replaceAll("\\s+", " ");
        if (name.length() < 2 || name.length() > NAME_MAX) {
            throw new InvalidPlanDataException("Nome do acréscimo deve ter entre 2 e " + NAME_MAX + " caracteres.");
        }
        return name;
    }
}
