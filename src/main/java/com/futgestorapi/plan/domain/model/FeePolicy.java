package com.futgestorapi.plan.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

/**
 * Regras de cobrança do grupo. Padrões: goleiro isento, licença sem cobrança, entrada proporcional.
 */
public record FeePolicy(
        GroupId groupId, boolean goalkeeperExempt, boolean onLeaveCharged, MidMonthEntryRule midMonthEntry) {

    public FeePolicy {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(midMonthEntry, "midMonthEntry");
    }

    public static FeePolicy defaults(GroupId groupId) {
        return new FeePolicy(groupId, true, false, MidMonthEntryRule.PRORATED);
    }

    public FeePolicy withGoalkeeperExempt(boolean value) {
        return new FeePolicy(groupId, value, onLeaveCharged, midMonthEntry);
    }

    public FeePolicy withOnLeaveCharged(boolean value) {
        return new FeePolicy(groupId, goalkeeperExempt, value, midMonthEntry);
    }

    public FeePolicy withMidMonthEntry(MidMonthEntryRule rule) {
        return new FeePolicy(groupId, goalkeeperExempt, onLeaveCharged, rule);
    }

    /**
     * A mensalidade se aplica a este membro ativo? (isenção individual é tratada à parte)
     */
    public boolean monthlyFeeApplies(boolean goalkeeper, boolean onLeave) {
        if (goalkeeper && goalkeeperExempt) {
            return false;
        }
        return !onLeave || onLeaveCharged;
    }
}
