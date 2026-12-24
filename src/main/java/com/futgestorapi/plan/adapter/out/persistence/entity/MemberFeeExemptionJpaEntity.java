package com.futgestorapi.plan.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "member_fee_exemption")
public class MemberFeeExemptionJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(name = "from_month", nullable = false)
    private LocalDate fromMonth;

    @Column(name = "until_month")
    private LocalDate untilMonth;

    @Column(name = "reason", length = 200)
    private String reason;

    protected MemberFeeExemptionJpaEntity() {
    }

    public MemberFeeExemptionJpaEntity(
            UUID id, UUID groupId, UUID memberId, LocalDate fromMonth, LocalDate untilMonth, String reason) {
        this.id = id;
        this.groupId = groupId;
        this.memberId = memberId;
        this.fromMonth = fromMonth;
        this.untilMonth = untilMonth;
        this.reason = reason;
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

    public LocalDate getFromMonth() {
        return fromMonth;
    }

    public LocalDate getUntilMonth() {
        return untilMonth;
    }

    public String getReason() {
        return reason;
    }
}
