package com.futgestorapi.plan.adapter.out.persistence.mapper;

import com.futgestorapi.plan.adapter.out.persistence.entity.MemberFeeExemptionJpaEntity;
import com.futgestorapi.plan.domain.model.ExemptionId;
import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;

public final class MemberFeeExemptionPersistenceMapper {

    private MemberFeeExemptionPersistenceMapper() {
    }

    public static MemberFeeExemption toDomain(MemberFeeExemptionJpaEntity entity) {
        return new MemberFeeExemption(
                new ExemptionId(entity.getId()),
                new GroupId(entity.getGroupId()),
                entity.getMemberId(),
                YearMonth.from(entity.getFromMonth()),
                entity.getUntilMonth() == null ? null : YearMonth.from(entity.getUntilMonth()),
                entity.getReason());
    }

    public static MemberFeeExemptionJpaEntity toEntity(MemberFeeExemption exemption) {
        return new MemberFeeExemptionJpaEntity(
                exemption.id().value(),
                exemption.groupId().value(),
                exemption.memberId(),
                exemption.from().atDay(1),
                exemption.until() == null ? null : exemption.until().atDay(1),
                exemption.reason());
    }
}
