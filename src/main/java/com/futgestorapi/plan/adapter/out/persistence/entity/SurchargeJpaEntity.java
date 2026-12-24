package com.futgestorapi.plan.adapter.out.persistence.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.*;

@Entity
@Table(name = "surcharge")
public class SurchargeJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(name = "name", nullable = false, length = 60)
    private String name;

    @Column(name = "recurring", nullable = false)
    private boolean recurring;

    @Column(name = "first_month", nullable = false)
    private LocalDate firstMonth;

    @Column(name = "inactive_from")
    private LocalDate inactiveFrom;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "surcharge_price", joinColumns = @JoinColumn(name = "surcharge_id"))
    private List<SurchargePriceJpaEmbeddable> prices = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "surcharge_exempt_member", joinColumns = @JoinColumn(name = "surcharge_id"))
    @Column(name = "member_id", nullable = false)
    private Set<UUID> exemptMembers = new HashSet<>();

    protected SurchargeJpaEntity() {
    }

    public SurchargeJpaEntity(
            UUID id,
            UUID groupId,
            String name,
            boolean recurring,
            LocalDate firstMonth,
            LocalDate inactiveFrom,
            List<SurchargePriceJpaEmbeddable> prices,
            Set<UUID> exemptMembers) {
        this.id = id;
        this.groupId = groupId;
        this.name = name;
        this.recurring = recurring;
        this.firstMonth = firstMonth;
        this.inactiveFrom = inactiveFrom;
        this.prices = new ArrayList<>(prices);
        this.exemptMembers = new HashSet<>(exemptMembers);
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getName() {
        return name;
    }

    public boolean isRecurring() {
        return recurring;
    }

    public LocalDate getFirstMonth() {
        return firstMonth;
    }

    public LocalDate getInactiveFrom() {
        return inactiveFrom;
    }

    public List<SurchargePriceJpaEmbeddable> getPrices() {
        return prices;
    }

    public Set<UUID> getExemptMembers() {
        return exemptMembers;
    }
}
