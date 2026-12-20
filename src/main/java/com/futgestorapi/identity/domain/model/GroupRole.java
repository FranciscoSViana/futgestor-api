package com.futgestorapi.identity.domain.model;

public enum GroupRole {
    /**
     * Administra o grupo. Um grupo pode ter mais de uma pessoa gestora.
     */
    MANAGER,
    /**
     * Participante do grupo.
     */
    MEMBER
}
