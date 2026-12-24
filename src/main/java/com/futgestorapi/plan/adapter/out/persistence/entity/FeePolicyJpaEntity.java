package com.futgestorapi.plan.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "fee_policy")
public class FeePolicyJpaEntity {

    @Id
    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(name = "goalkeeper_exempt", nullable = false)
    private boolean goalkeeperExempt;

    @Column(name = "on_leave_charged", nullable = false)
    private boolean onLeaveCharged;

    @Column(name = "mid_month_entry", nullable = false, length = 10)
    private String midMonthEntry;

    protected FeePolicyJpaEntity() {
    }

    public FeePolicyJpaEntity(UUID groupId, boolean goalkeeperExempt, boolean onLeaveCharged, String midMonthEntry) {
        this.groupId = groupId;
        this.goalkeeperExempt = goalkeeperExempt;
        this.onLeaveCharged = onLeaveCharged;
        this.midMonthEntry = midMonthEntry;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public boolean isGoalkeeperExempt() {
        return goalkeeperExempt;
    }

    public boolean isOnLeaveCharged() {
        return onLeaveCharged;
    }

    public String getMidMonthEntry() {
        return midMonthEntry;
    }
}
