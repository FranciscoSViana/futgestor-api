package com.futgestorapi.billing.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "billing_notification_settings")
public class BillingNotificationSettingsJpaEntity {

    @Id
    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "group_message_enabled", nullable = false)
    private boolean groupMessageEnabled;

    @Column(name = "individual_message_enabled", nullable = false)
    private boolean individualMessageEnabled;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled;

    @Column(name = "sms_enabled", nullable = false)
    private boolean smsEnabled;

    @Column(name = "reminder_offsets", nullable = false, length = 40)
    private String reminderOffsets;

    @Column(name = "group_template", length = 1000)
    private String groupTemplate;

    @Column(name = "individual_template", length = 1000)
    private String individualTemplate;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by", nullable = false)
    private String updatedBy;

    protected BillingNotificationSettingsJpaEntity() {
    }

    public BillingNotificationSettingsJpaEntity(
            UUID groupId, boolean groupMessageEnabled, boolean individualMessageEnabled, boolean emailEnabled,
            boolean smsEnabled, String reminderOffsets, String groupTemplate, String individualTemplate,
            Instant updatedAt, String updatedBy) {
        this.groupId = groupId;
        this.groupMessageEnabled = groupMessageEnabled;
        this.individualMessageEnabled = individualMessageEnabled;
        this.emailEnabled = emailEnabled;
        this.smsEnabled = smsEnabled;
        this.reminderOffsets = reminderOffsets;
        this.groupTemplate = groupTemplate;
        this.individualTemplate = individualTemplate;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public boolean isGroupMessageEnabled() {
        return groupMessageEnabled;
    }

    public boolean isIndividualMessageEnabled() {
        return individualMessageEnabled;
    }

    public boolean isEmailEnabled() {
        return emailEnabled;
    }

    public boolean isSmsEnabled() {
        return smsEnabled;
    }

    public String getReminderOffsets() {
        return reminderOffsets;
    }

    public String getGroupTemplate() {
        return groupTemplate;
    }

    public String getIndividualTemplate() {
        return individualTemplate;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }
}
