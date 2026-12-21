package com.futgestorapi.shared.domain.model;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * O que a cobrança precisa de saber de um membro. O módulo de membros fornece; a cobrança só consome.
 */
public record BillableMember(UUID memberId, LocalDate joinedOn, boolean goalkeeper, BillableMemberStatus status) {

    public BillableMember {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(joinedOn, "joinedOn");
        Objects.requireNonNull(status, "status");
    }
}
