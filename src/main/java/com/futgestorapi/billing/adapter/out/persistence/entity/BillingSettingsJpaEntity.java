package com.futgestorapi.billing.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "billing_settings")
public class BillingSettingsJpaEntity {

    @Id
    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "due_day", nullable = false)
    private int dueDay;

    protected BillingSettingsJpaEntity() {
    }

    public BillingSettingsJpaEntity(UUID groupId, int dueDay) {
        this.groupId = groupId;
        this.dueDay = dueDay;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public int getDueDay() {
        return dueDay;
    }
}
