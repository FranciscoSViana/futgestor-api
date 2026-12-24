package com.futgestorapi.billing.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "member_month_setting")
public class MemberMonthSettingJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "member_id", nullable = false, updatable = false)
    private UUID memberId;

    @Column(name = "reference_month", nullable = false, updatable = false)
    private LocalDate referenceMonth;

    @Column(name = "treatment", nullable = false, length = 10)
    private String treatment;

    @Column(name = "due_day")
    private Integer dueDay;

    @Column(name = "billable_days")
    private Integer billableDays;

    protected MemberMonthSettingJpaEntity() {
    }

    public MemberMonthSettingJpaEntity(
            UUID id,
            UUID groupId,
            UUID memberId,
            LocalDate referenceMonth,
            String treatment,
            Integer dueDay,
            Integer billableDays) {
        this.id = id;
        this.groupId = groupId;
        this.memberId = memberId;
        this.referenceMonth = referenceMonth;
        this.treatment = treatment;
        this.dueDay = dueDay;
        this.billableDays = billableDays;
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

    public String getTreatment() {
        return treatment;
    }

    public Integer getDueDay() {
        return dueDay;
    }

    public Integer getBillableDays() {
        return billableDays;
    }
}
