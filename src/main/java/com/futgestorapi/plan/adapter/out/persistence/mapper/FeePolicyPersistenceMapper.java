package com.futgestorapi.plan.adapter.out.persistence.mapper;

import com.futgestorapi.plan.adapter.out.persistence.entity.FeePolicyJpaEntity;
import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.plan.domain.model.MidMonthEntryRule;
import com.futgestorapi.shared.domain.model.GroupId;

public final class FeePolicyPersistenceMapper {

    private FeePolicyPersistenceMapper() {
    }

    public static FeePolicy toDomain(FeePolicyJpaEntity entity) {
        return new FeePolicy(
                new GroupId(entity.getGroupId()),
                entity.isGoalkeeperExempt(),
                entity.isOnLeaveCharged(),
                MidMonthEntryRule.valueOf(entity.getMidMonthEntry()));
    }

    public static FeePolicyJpaEntity toEntity(FeePolicy policy) {
        return new FeePolicyJpaEntity(
                policy.groupId().value(),
                policy.goalkeeperExempt(),
                policy.onLeaveCharged(),
                policy.midMonthEntry().name());
    }
}
