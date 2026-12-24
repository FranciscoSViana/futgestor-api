package com.futgestorapi.plan.adapter.out.persistence.mapper;

import com.futgestorapi.plan.adapter.out.persistence.entity.MonthlyFeePlanJpaEntity;
import com.futgestorapi.plan.adapter.out.persistence.entity.MonthlyFeePriceJpaEmbeddable;
import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.domain.model.PriceSchedule;

import java.time.YearMonth;
import java.util.List;

public final class MonthlyFeePlanPersistenceMapper {

    private MonthlyFeePlanPersistenceMapper() {
    }

    public static MonthlyFeePlan toDomain(MonthlyFeePlanJpaEntity entity) {
        List<PriceSchedule.Entry> entries = entity.getPrices().stream()
                .map(price -> new PriceSchedule.Entry(
                        YearMonth.from(price.getEffectiveFrom()), Money.of(price.getAmount())))
                .toList();
        return new MonthlyFeePlan(new GroupId(entity.getGroupId()), new PriceSchedule(entries));
    }

    public static MonthlyFeePlanJpaEntity toEntity(MonthlyFeePlan plan) {
        List<MonthlyFeePriceJpaEmbeddable> prices = plan.fee().entries().stream()
                .map(entry -> new MonthlyFeePriceJpaEmbeddable(
                        entry.effectiveFrom().atDay(1), entry.amount().amount()))
                .toList();
        return new MonthlyFeePlanJpaEntity(plan.groupId().value(), prices);
    }
}
