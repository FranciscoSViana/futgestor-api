package com.futgestorapi.plan.adapter.out.persistence.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "monthly_fee_plan")
public class MonthlyFeePlanJpaEntity {

    @Id
    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "monthly_fee_price", joinColumns = @JoinColumn(name = "group_id"))
    private List<MonthlyFeePriceJpaEmbeddable> prices = new ArrayList<>();

    protected MonthlyFeePlanJpaEntity() {
    }

    public MonthlyFeePlanJpaEntity(UUID groupId, List<MonthlyFeePriceJpaEmbeddable> prices) {
        this.groupId = groupId;
        this.prices = new ArrayList<>(prices);
    }

    public UUID getGroupId() {
        return groupId;
    }

    public List<MonthlyFeePriceJpaEmbeddable> getPrices() {
        return prices;
    }
}
