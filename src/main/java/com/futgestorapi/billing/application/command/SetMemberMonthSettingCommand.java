package com.futgestorapi.billing.application.command;

import com.futgestorapi.billing.domain.model.MonthTreatment;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.Objects;
import java.util.UUID;

/**
 * {@code dueDay} e {@code billableDays} são opcionais; vazio significa "usar o padrão do grupo/do cálculo".
 */
public record SetMemberMonthSettingCommand(
        GroupId groupId,
        YearMonth month,
        UUID memberId,
        MonthTreatment treatment,
        Integer dueDay,
        Integer billableDays,
        String requestedBy) {

    public SetMemberMonthSettingCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(month, "month");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(treatment, "treatment");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
