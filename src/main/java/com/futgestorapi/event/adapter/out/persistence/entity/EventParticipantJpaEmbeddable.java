package com.futgestorapi.event.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.UUID;

@Embeddable
public class EventParticipantJpaEmbeddable {

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(name = "weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal weight;

    protected EventParticipantJpaEmbeddable() {
    }

    public EventParticipantJpaEmbeddable(UUID memberId, BigDecimal weight) {
        this.memberId = memberId;
        this.weight = weight;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public BigDecimal getWeight() {
        return weight;
    }
}
