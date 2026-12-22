package com.futgestorapi.identity.domain.model;

import com.futgestorapi.identity.domain.exception.InvitationAlreadyUsedException;
import com.futgestorapi.identity.domain.exception.InvitationExpiredException;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Convite para uma pessoa entrar num grupo com um papel. Do ‘token’ só se guarda o hash.
 * {@code invitedBy} nulo significa convite de sistema (usado para criar o primeiro gestor de um grupo).
 * {@code memberId} opcional: cadastro de membro que a conta vai assumir ao aceitar o convite.
 */
public record Invitation(
        InvitationId id,
        GroupId groupId,
        Email email,
        String fullName,
        GroupRole role,
        String tokenHash,
        UserId invitedBy,
        Instant createdAt,
        Instant expiresAt,
        InvitationStatus status,
        Instant acceptedAt,
        UUID memberId) { // NOVO

    public Invitation {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(groupId, "groupId must not be null");
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(fullName, "fullName must not be null");
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(tokenHash, "tokenHash must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        Objects.requireNonNull(status, "status must not be null");
        fullName = fullName.strip();
        if (fullName.isEmpty()) {
            throw new IllegalArgumentException("fullName must not be blank");
        }
        if (tokenHash.isBlank()) {
            throw new IllegalArgumentException("tokenHash must not be blank");
        }
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("expiresAt must be after createdAt");
        }
        if ((status == InvitationStatus.ACCEPTED) != (acceptedAt != null)) {
            throw new IllegalArgumentException("acceptedAt must be set only for accepted invitations");
        }
    }

    /**
     * Convite sem vínculo a cadastro de membro (convite de sistema e convites antigos).
     */
    public Invitation( // NOVO
                       InvitationId id,
                       GroupId groupId,
                       Email email,
                       String fullName,
                       GroupRole role,
                       String tokenHash,
                       UserId invitedBy,
                       Instant createdAt,
                       Instant expiresAt,
                       InvitationStatus status,
                       Instant acceptedAt) {
        this(id, groupId, email, fullName, role, tokenHash, invitedBy, createdAt, expiresAt, status, acceptedAt, null);
    }

    public static Invitation issue(
            InvitationId id,
            GroupId groupId,
            Email email,
            String fullName,
            GroupRole role,
            String tokenHash,
            UserId invitedBy,
            Instant now,
            Duration validity) {
        return issue(id, groupId, email, fullName, role, tokenHash, invitedBy, now, validity, null);
    }

    public static Invitation issue( // NOVO
                                    InvitationId id,
                                    GroupId groupId,
                                    Email email,
                                    String fullName,
                                    GroupRole role,
                                    String tokenHash,
                                    UserId invitedBy,
                                    Instant now,
                                    Duration validity,
                                    UUID memberId) {
        Objects.requireNonNull(now, "now must not be null");
        Objects.requireNonNull(validity, "validity must not be null");
        if (validity.isZero() || validity.isNegative()) {
            throw new IllegalArgumentException("validity must be positive");
        }
        return new Invitation(id, groupId, email, fullName, role, tokenHash, invitedBy,
                now, now.plus(validity), InvitationStatus.PENDING, null, memberId);
    }

    /**
     * Expira exatamente no instante {@code expiresAt}: a partir dele, não aceita mais.
     */
    public boolean isExpiredAt(Instant moment) {
        return !moment.isBefore(expiresAt);
    }

    public Invitation accept(Instant moment) {
        if (status != InvitationStatus.PENDING) {
            throw new InvitationAlreadyUsedException();
        }
        if (isExpiredAt(moment)) {
            throw new InvitationExpiredException();
        }
        return new Invitation(id, groupId, email, fullName, role, tokenHash, invitedBy,
                createdAt, expiresAt, InvitationStatus.ACCEPTED, moment, memberId);
    }

    public Invitation revoke() {
        if (status != InvitationStatus.PENDING) {
            throw new InvitationAlreadyUsedException();
        }
        return new Invitation(id, groupId, email, fullName, role, tokenHash, invitedBy,
                createdAt, expiresAt, InvitationStatus.REVOKED, null, memberId);
    }

    @Override
    public String toString() {
        return "Invitation[id=" + id + ", groupId=" + groupId + ", email=" + email
                + ", role=" + role + ", status=" + status + "]";
    }
}
