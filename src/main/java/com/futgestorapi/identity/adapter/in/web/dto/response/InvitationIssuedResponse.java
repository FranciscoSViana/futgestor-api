package com.futgestorapi.identity.adapter.in.web.dto.response;

import java.time.Instant;
import java.util.UUID;

/**
 * O token só aparece aqui, uma vez. Depois disso nem o servidor consegue recuperá-lo.
 */
public record InvitationIssuedResponse(UUID invitationId, String token, Instant expiresAt) {

    @Override
    public String toString() {
        return "InvitationIssuedResponse[invitationId=" + invitationId + ", token=***, expiresAt=" + expiresAt + "]";
    }
}
