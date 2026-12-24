package com.futgestorapi.member.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Registro de uma ação de privacidade sobre um membro. Não carrega nenhum dado pessoal, só quem, o quê e quando.
 */
public record PrivacyAuditEntry(
        UUID id, GroupId groupId, MemberId memberId, PrivacyAuditAction action, String performedBy,
        Instant performedAt) {

    public PrivacyAuditEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(performedBy, "performedBy");
        Objects.requireNonNull(performedAt, "performedAt");
    }

    public static PrivacyAuditEntry of(
            GroupId groupId, MemberId memberId, PrivacyAuditAction action, String performedBy, Instant performedAt) {
        return new PrivacyAuditEntry(UUID.randomUUID(), groupId, memberId, action, performedBy, performedAt);
    }
}
