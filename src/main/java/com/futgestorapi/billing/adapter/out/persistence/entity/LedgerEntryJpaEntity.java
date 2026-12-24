package com.futgestorapi.billing.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Immutable
@Table(name = "billing_ledger_entries")
public class LedgerEntryJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "member_id", nullable = false, updatable = false)
    private UUID memberId;

    @Column(name = "charge_id", updatable = false)
    private UUID chargeId;

    @Column(name = "kind", nullable = false, updatable = false, length = 20)
    private String kind;

    @Column(name = "amount", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "occurred_on", nullable = false, updatable = false)
    private LocalDate occurredOn;

    @Column(name = "method", nullable = false, updatable = false, length = 20)
    private String method;

    @Column(name = "note", updatable = false, length = 200)
    private String note;

    @Column(name = "reverses_entry_id", updatable = false)
    private UUID reversesEntryId;

    @Column(name = "recorded_by", nullable = false, updatable = false)
    private String recordedBy;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    protected LedgerEntryJpaEntity() {
    }

    public LedgerEntryJpaEntity(
            UUID id, UUID groupId, UUID memberId, UUID chargeId, String kind, BigDecimal amount,
            LocalDate occurredOn, String method, String note, UUID reversesEntryId, String recordedBy,
            Instant recordedAt) {
        this.id = id;
        this.groupId = groupId;
        this.memberId = memberId;
        this.chargeId = chargeId;
        this.kind = kind;
        this.amount = amount;
        this.occurredOn = occurredOn;
        this.method = method;
        this.note = note;
        this.reversesEntryId = reversesEntryId;
        this.recordedBy = recordedBy;
        this.recordedAt = recordedAt;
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

    public UUID getChargeId() {
        return chargeId;
    }

    public String getKind() {
        return kind;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getOccurredOn() {
        return occurredOn;
    }

    public String getMethod() {
        return method;
    }

    public String getNote() {
        return note;
    }

    public UUID getReversesEntryId() {
        return reversesEntryId;
    }

    public String getRecordedBy() {
        return recordedBy;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
