package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

/**
 * Configuração de cobrança do grupo. Hoje: o dia de vencimento padrão (ajustável por membro e mês).
 */
public record BillingSettings(GroupId groupId, int dueDay) {

    public static final int DEFAULT_DUE_DAY = 10;

    public BillingSettings {
        Objects.requireNonNull(groupId, "groupId");
        DueDateRule.requireValidDay(dueDay);
    }

    public static BillingSettings defaults(GroupId groupId) {
        return new BillingSettings(groupId, DEFAULT_DUE_DAY);
    }

    public BillingSettings withDueDay(int newDueDay) {
        return new BillingSettings(groupId, newDueDay);
    }
}
