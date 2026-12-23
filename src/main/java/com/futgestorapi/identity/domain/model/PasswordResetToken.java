package com.futgestorapi.identity.domain.model;

import com.futgestorapi.identity.domain.exception.PasswordResetLinkInvalidException;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Link de uso único para redefinir a senha. Do ‘token’ só se guarda o hash.
 * {@code requestedBy} nulo = a própria pessoa pediu (esqueci minha senha).
 * {@code usedAt} preenchido = já usado ou substituído por um pedido mais novo.
 */
public record PasswordResetToken(
        UUID id,
        UserId userId,
        String tokenHash,
        RecoveryChannel channel,
        UserId requestedBy,
        Instant createdAt,
        Instant expiresAt,
        Instant usedAt) {

    public PasswordResetToken {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(tokenHash, "tokenHash must not be null");
        Objects.requireNonNull(channel, "channel must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        if (tokenHash.isBlank()) {
            throw new IllegalArgumentException("tokenHash must not be blank");
        }
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("expiresAt must be after createdAt");
        }
    }

    public static PasswordResetToken issue(
            UUID id,
            UserId userId,
            String tokenHash,
            RecoveryChannel channel,
            UserId requestedBy,
            Instant now,
            Duration validity) {
        Objects.requireNonNull(now, "now must not be null");
        Objects.requireNonNull(validity, "validity must not be null");
        if (validity.isZero() || validity.isNegative()) {
            throw new IllegalArgumentException("validity must be positive");
        }
        return new PasswordResetToken(id, userId, tokenHash, channel, requestedBy, now, now.plus(validity), null);
    }

    /**
     * Expira exatamente em {@code expiresAt}: a partir dele, não vale mais.
     */
    public boolean isUsableAt(Instant moment) {
        return usedAt == null && moment.isBefore(expiresAt);
    }

    /**
     * Gasta o link. Usado, expirado ou substituído: a mesma exceção, sem dizer qual dos casos.
     */
    public PasswordResetToken consume(Instant moment) {
        if (!isUsableAt(moment)) {
            throw new PasswordResetLinkInvalidException();
        }
        return new PasswordResetToken(id, userId, tokenHash, channel, requestedBy, createdAt, expiresAt, moment);
    }

    @Override
    public String toString() {
        return "PasswordResetToken[id=" + id + ", userId=" + userId + ", channel=" + channel
                + ", expiresAt=" + expiresAt + ", used=" + (usedAt != null) + "]";
    }
}
