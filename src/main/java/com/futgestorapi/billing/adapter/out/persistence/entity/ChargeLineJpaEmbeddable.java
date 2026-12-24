package com.futgestorapi.billing.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.UUID;

@Embeddable
public class ChargeLineJpaEmbeddable {

    @Column(name = "kind", nullable = false, length = 12)
    private String kind;

    @Column(name = "description", nullable = false, length = 120)
    private String description;

    @Column(name = "source_id")
    private UUID sourceId;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    protected ChargeLineJpaEmbeddable() {
    }

    public ChargeLineJpaEmbeddable(String kind, String description, UUID sourceId, BigDecimal amount) {
        this.kind = kind;
        this.description = description;
        this.sourceId = sourceId;
        this.amount = amount;
    }

    public String getKind() {
        return kind;
    }

    public String getDescription() {
        return description;
    }

    public UUID getSourceId() {
        return sourceId;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
