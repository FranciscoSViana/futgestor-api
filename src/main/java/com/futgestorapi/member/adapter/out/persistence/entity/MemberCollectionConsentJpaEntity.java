package com.futgestorapi.member.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "member_collection_consent")
public class MemberCollectionConsentJpaEntity {

    @Id
    @Column(name = "member_id", nullable = false, updatable = false)
    private UUID memberId;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "whatsapp", nullable = false)
    private boolean whatsapp;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MemberCollectionConsentJpaEntity() {
    }

    public MemberCollectionConsentJpaEntity(UUID memberId, UUID groupId, boolean whatsapp, Instant updatedAt) {
        this.memberId = memberId;
        this.groupId = groupId;
        this.whatsapp = whatsapp;
        this.updatedAt = updatedAt;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public boolean isWhatsapp() {
        return whatsapp;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
