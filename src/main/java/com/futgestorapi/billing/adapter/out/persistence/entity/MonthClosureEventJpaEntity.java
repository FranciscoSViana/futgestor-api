package com.futgestorapi.billing.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "billing_month_closure_events")
public class MonthClosureEventJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "reference_month", nullable = false, updatable = false, length = 7)
    private String referenceMonth;

    @Column(name = "action", nullable = false, updatable = false, length = 10)
    private String action;

    @Column(name = "reason", updatable = false, length = 200)
    private String reason;

    @Column(name = "performed_by", nullable = false, updatable = false)
    private String performedBy;

    @Column(name = "performed_at", nullable = false, updatable = false)
    private Instant performedAt;

    protected MonthClosureEventJpaEntity() {
    }

    public MonthClosureEventJpaEntity(
            UUID id, UUID groupId, String referenceMonth, String action, String reason, String performedBy,
            Instant performedAt) {
        this.id = id;
        this.groupId = groupId;
        this.referenceMonth = referenceMonth;
        this.action = action;
        this.reason = reason;
        this.performedBy = performedBy;
        this.performedAt = performedAt;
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

    public String getAction() {
        return action;
    }

    public String getReason() {
        return reason;
    }

    public String getPerformedBy() {
        return performedBy;
    }

    public Instant getPerformedAt() {
        return performedAt;
    }
}
