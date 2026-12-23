package com.futgestorapi.identity.application.command;

import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;
import java.util.UUID;

/**
 * Pedido do gestor: novo link de redefinição para um membro do grupo.
 */
public record IssuePasswordResetCommand(
        GroupId groupId, String requesterEmail, UUID memberId, RecoveryChannel channel) {

    public IssuePasswordResetCommand {
        Objects.requireNonNull(groupId, "groupId must not be null");
        Objects.requireNonNull(requesterEmail, "requesterEmail must not be null");
        Objects.requireNonNull(memberId, "memberId must not be null");
        Objects.requireNonNull(channel, "channel must not be null");
    }
}
