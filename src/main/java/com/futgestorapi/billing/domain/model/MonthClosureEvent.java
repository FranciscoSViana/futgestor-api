package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Objects;
import java.util.UUID;

/**
 * Registro imutável de um fechamento ou reabertura.
 */
public record MonthClosureEvent(
        UUID id, GroupId groupId, YearMonth month, MonthClosureAction action, String reason, String performedBy,
        Instant performedAt) {

    public MonthClosureEvent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(month, "month");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(performedBy, "performedBy");
        Objects.requireNonNull(performedAt, "performedAt");
    }

    /**
     * O evento espelha o estado resultante da ação, então os dois nunca divergem.
     */
    public static MonthClosureEvent recording(MonthClosureAction action, MonthClosure state) {
        return new MonthClosureEvent(UUID.randomUUID(), state.groupId(), state.month(), action, state.reason(),
                state.changedBy(), state.changedAt());
    }
}
