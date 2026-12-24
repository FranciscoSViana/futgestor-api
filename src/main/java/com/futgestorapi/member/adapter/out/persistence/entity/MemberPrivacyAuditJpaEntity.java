package com.futgestorapi.member.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "member_privacy_audit")
public class MemberPrivacyAuditJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "member_id", nullable = false, updatable = false)
    private UUID memberId;

    @Column(name = "action", nullable = false, updatable = false, length = 20)
    private String action;

    @Column(name = "performed_by", nullable = false, updatable = false, length = 255)
    private String performedBy;

    @Column(name = "performed_at", nullable = false, updatable = false)
    private Instant performedAt;

    protected MemberPrivacyAuditJpaEntity() {
    }

    public MemberPrivacyAuditJpaEntity(
            UUID id, UUID groupId, UUID memberId, String action, String performedBy, Instant performedAt) {
        this.id = id;
        this.groupId = groupId;
        this.memberId = memberId;
        this.action = action;
        this.performedBy = performedBy;
        this.performedAt = performedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public String getAction() {
        return action;
    }

    public String getPerformedBy() {
        return performedBy;
    }

    public Instant getPerformedAt() {
        return performedAt;
    }
}
