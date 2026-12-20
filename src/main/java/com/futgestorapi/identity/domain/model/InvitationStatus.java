package com.futgestorapi.identity.domain.model;

public enum InvitationStatus {
    /**
     * Aguardando aceite (pode estar expirado; isso se calcula pela data).
     */
    PENDING,
    ACCEPTED,
    REVOKED
}
