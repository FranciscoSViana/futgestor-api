package com.futgestorapi.billing.application.command;

import com.futgestorapi.billing.domain.model.NotificationScope;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * {@code scope}, {@code asOf} e {@code offsets} são opcionais: sem eles valem ALL, hoje e os dias configurados.
 * Com {@code allOverdue}, entram todas as cobranças vencidas, e os dias de lembrete são ignorados.
 */
public record BuildCollectionMessagesCommand(
        GroupId groupId, NotificationScope scope, LocalDate asOf, List<Integer> offsets, boolean allOverdue,
        String requestedBy) {

    public BuildCollectionMessagesCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
