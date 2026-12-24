package com.futgestorapi.member.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.Instant;
import java.util.Objects;

/**
 * Autorização do membro para receber cobrança pelo WhatsApp. A ausência de registro significa "não autorizou".
 */
public record CollectionConsent(MemberId memberId, GroupId groupId, boolean whatsapp, Instant updatedAt) {

    public CollectionConsent {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
