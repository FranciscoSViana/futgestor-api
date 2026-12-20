package com.futgestorapi.identity.domain.model;

public enum UserStatus {
    /** Convidada, ainda sem senha definida. */
    PENDING,
    /** Pode entrar no sistema. */
    ACTIVE,
    /** Acesso bloqueado. */
    DISABLED
}
