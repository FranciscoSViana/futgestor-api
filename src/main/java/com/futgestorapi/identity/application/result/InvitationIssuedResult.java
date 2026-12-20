package com.futgestorapi.identity.application.result;

import com.futgestorapi.identity.domain.model.InvitationId;

import java.time.Instant;

/**
 * O token só existe aqui: é mostrado uma vez ao gestor e nunca mais pode ser recuperado.
 */
public record InvitationIssuedResult(InvitationId invitationId, String token, Instant expiresAt) {

    @Override
    public String toString() {
        return "InvitationIssuedResult[invitationId=" + invitationId + ", token=***, expiresAt=" + expiresAt + "]";
    }
}
