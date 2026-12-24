package com.futgestorapi.identity.adapter.out.persistence.entity;

import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.InvitationStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "invitation")
public class InvitationJpaEntity {

    @Id
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(nullable = false)
    private String email;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GroupRole role;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "invited_by")
    private UUID invitedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvitationStatus status;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "member_id") // NOVO
    private UUID memberId;

    protected InvitationJpaEntity() {
        // exigido pelo JPA
    }

    public InvitationJpaEntity(
            UUID id,
            UUID groupId,
            String email,
            String fullName,
            GroupRole role,
            String tokenHash,
            UUID invitedBy,
            Instant createdAt,
            Instant expiresAt,
            InvitationStatus status,
            Instant acceptedAt,
            UUID memberId) { // NOVO
        this.id = id;
        this.groupId = groupId;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.tokenHash = tokenHash;
        this.invitedBy = invitedBy;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.status = status;
        this.acceptedAt = acceptedAt;
        this.memberId = memberId; // NOVO
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public GroupRole getRole() {
        return role;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public UUID getInvitedBy() {
        return invitedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public Instant getAcceptedAt() {
        return acceptedAt;
    }

    public UUID getMemberId() { // NOVO
        return memberId;
    }
}
