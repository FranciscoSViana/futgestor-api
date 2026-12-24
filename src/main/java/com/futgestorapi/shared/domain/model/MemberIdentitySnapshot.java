package com.futgestorapi.shared.domain.model;

import java.time.Instant;
import java.util.List;

/**
 * Dados de identidade ligados a um membro (e-mail da conta e convites), entregues pelo módulo de identidade
 * ao de membros para a exportação LGPD, sem que um conheça o modelo do outro.
 */
public record MemberIdentitySnapshot(String accountEmail, List<InvitationData> invitations) {

    public MemberIdentitySnapshot {
        invitations = invitations == null ? List.of() : List.copyOf(invitations);
    }

    public record InvitationData(String email, String status, Instant createdAt, Instant acceptedAt) {
    }
}
