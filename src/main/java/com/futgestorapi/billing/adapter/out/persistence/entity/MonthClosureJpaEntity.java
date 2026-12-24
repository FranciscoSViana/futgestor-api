package com.futgestorapi.billing.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "billing_month_closure")
public class MonthClosureJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "reference_month", nullable = false, updatable = false, length = 7)
    private String referenceMonth;

    @Column(name = "status", nullable = false, length = 10)
    private String status;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    @Column(name = "changed_by", nullable = false)
    private String changedBy;

    @Column(name = "reason", length = 200)
    private String reason;

    protected MonthClosureJpaEntity() {
    }

    public MonthClosureJpaEntity(
            UUID id, UUID groupId, String referenceMonth, String status, Instant changedAt, String changedBy,
            String reason) {
        this.id = id;
        this.groupId = groupId;
        this.referenceMonth = referenceMonth;
        this.status = status;
        this.changedAt = changedAt;
        this.changedBy = changedBy;
        this.reason = reason;
    }

    public void apply(String status, Instant changedAt, String changedBy, String reason) {
        this.status = status;
        this.changedAt = changedAt;
        this.changedBy = changedBy;
        this.reason = reason;
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getReferenceMonth() {
        return referenceMonth;
    }

    public String getStatus() {
        return status;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public String getReason() {
        return reason;
    }
}
