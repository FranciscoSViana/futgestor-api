package com.futgestorapi.plan.domain.model;

import com.futgestorapi.plan.domain.exception.InvalidPlanDataException;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.Objects;
import java.util.UUID;

/**
 * Isenção da mensalidade para um membro, de {@code from} até {@code until} (nulo = sem data de fim).
 */
public record MemberFeeExemption(
        ExemptionId id, GroupId groupId, UUID memberId, YearMonth from, YearMonth until, String reason) {

    public static final int REASON_MAX = 200;

    public MemberFeeExemption {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(from, "from");
        if (until != null && until.isBefore(from)) {
            throw new InvalidPlanDataException("O fim da isenção não pode ser antes do início.");
        }
        reason = normalizeReason(reason);
    }

    public static MemberFeeExemption grant(
            GroupId groupId, UUID memberId, YearMonth from, YearMonth until, String reason) {
        return new MemberFeeExemption(ExemptionId.newId(), groupId, memberId, from, until, reason);
    }

    public boolean appliesTo(YearMonth month) {
        return !month.isBefore(from) && (until == null || !month.isAfter(until));
    }

    /**
     * Encerra a isenção em {@code newUntil}, sem reescrever meses anteriores ao mês passado.
     */
    public MemberFeeExemption endAt(YearMonth newUntil, YearMonth currentMonth) {
        Objects.requireNonNull(newUntil, "newUntil");
        if (newUntil.isBefore(currentMonth.minusMonths(1))) {
            throw new InvalidPlanDataException("A isenção não pode terminar antes do mês passado.");
        }
        return new MemberFeeExemption(id, groupId, memberId, from, newUntil, reason);
    }

    private static String normalizeReason(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String reason = raw.trim();
        if (reason.length() > REASON_MAX) {
            throw new InvalidPlanDataException("O motivo deve ter no máximo " + REASON_MAX + " caracteres.");
        }
        return reason;
    }
}
