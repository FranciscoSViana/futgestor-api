package com.futgestorapi.billing.adapter.out.persistence.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "charge")
public class ChargeJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "member_id", nullable = false, updatable = false)
    private UUID memberId;

    @Column(name = "reference_month", nullable = false, updatable = false)
    private LocalDate referenceMonth;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "paid_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal paidAmount;

    @Column(name = "cancelled", nullable = false)
    private boolean cancelled;

    @Column(name = "adjusts_charge_id", updatable = false)
    private UUID adjustsChargeId;

    @Column(name = "event_id", updatable = false) // NOVO
    private UUID eventId; // NOVO

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "charge_line", joinColumns = @JoinColumn(name = "charge_id"))
    @OrderColumn(name = "line_order")
    private List<ChargeLineJpaEmbeddable> lines = new ArrayList<>();

    protected ChargeJpaEntity() {
    }

    public ChargeJpaEntity(
            UUID id,
            UUID groupId,
            UUID memberId,
            LocalDate referenceMonth,
            LocalDate dueDate,
            BigDecimal paidAmount,
            boolean cancelled,
            UUID adjustsChargeId,
            UUID eventId, // NOVO
            List<ChargeLineJpaEmbeddable> lines) {
        this.id = id;
        this.groupId = groupId;
        this.memberId = memberId;
        this.referenceMonth = referenceMonth;
        this.dueDate = dueDate;
        this.paidAmount = paidAmount;
        this.cancelled = cancelled;
        this.adjustsChargeId = adjustsChargeId;
        this.eventId = eventId; // NOVO
        this.lines = new ArrayList<>(lines);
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

    public LocalDate getReferenceMonth() {
        return referenceMonth;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public UUID getAdjustsChargeId() {
        return adjustsChargeId;
    }

    public UUID getEventId() { // NOVO
        return eventId; // NOVO
    } // NOVO

    public List<ChargeLineJpaEmbeddable> getLines() {
        return lines;
    }
}
