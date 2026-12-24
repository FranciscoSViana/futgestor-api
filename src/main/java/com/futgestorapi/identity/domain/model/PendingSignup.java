package com.futgestorapi.identity.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Pedido de cadastro aguardando a confirmação do e-mail. Ainda não é conta nem grupo. Guarda só hashes: da senha
 * (BCrypt), do token do link (SHA-256) e do IP de origem.
 */
public record PendingSignup(
        UUID id,
        Email email,
        String fullName,
        String passwordHash,
        String groupName,
        String tokenHash,
        String termsVersion,
        Instant termsAcceptedAt,
        String ipHash,
        Instant createdAt,
        Instant expiresAt,
        Instant confirmedAt) {

    public PendingSignup {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(fullName, "fullName must not be null");
        Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        Objects.requireNonNull(groupName, "groupName must not be null");
        Objects.requireNonNull(tokenHash, "tokenHash must not be null");
        Objects.requireNonNull(termsVersion, "termsVersion must not be null");
        Objects.requireNonNull(termsAcceptedAt, "termsAcceptedAt must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        fullName = fullName.strip();
        groupName = groupName.strip();
        if (fullName.isEmpty()) {
            throw new IllegalArgumentException("fullName must not be blank");
        }
        if (groupName.isEmpty()) {
            throw new IllegalArgumentException("groupName must not be blank");
        }
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("expiresAt must be after createdAt");
        }
    }

    public static PendingSignup create(
            UUID id, Email email, String fullName, String passwordHash, String groupName, String tokenHash,
            String termsVersion, String ipHash, Instant now, Duration validity) {
        return new PendingSignup(id, email, fullName, passwordHash, groupName, tokenHash, termsVersion, now, ipHash,
                now, now.plus(validity), null);
    }

    public boolean usableAt(Instant now) {
        return confirmedAt == null && now.isBefore(expiresAt);
    }

    public PendingSignup confirmedAt(Instant now) {
        return new PendingSignup(id, email, fullName, passwordHash, groupName, tokenHash, termsVersion,
                termsAcceptedAt, ipHash, createdAt, expiresAt, now);
    }

    /**
     * Nunca imprime senha, token ou e-mail em logs.
     */
    @Override
    public String toString() {
        return "PendingSignup[id=" + id + ", expiresAt=" + expiresAt + ", confirmed=" + (confirmedAt != null) + "]";
    }
}
