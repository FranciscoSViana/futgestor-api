package com.futgestorapi.plan.adapter.out.persistence.mapper;

import com.futgestorapi.plan.adapter.out.persistence.entity.SurchargeJpaEntity;
import com.futgestorapi.plan.adapter.out.persistence.entity.SurchargePriceJpaEmbeddable;
import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.domain.model.PriceSchedule;

import java.time.YearMonth;
import java.util.List;

public final class SurchargePersistenceMapper {

    private SurchargePersistenceMapper() {
    }

    public static Surcharge toDomain(SurchargeJpaEntity entity) {
        List<PriceSchedule.Entry> entries = entity.getPrices().stream()
                .map(price -> new PriceSchedule.Entry(
                        YearMonth.from(price.getEffectiveFrom()), Money.of(price.getAmount())))
                .toList();
        YearMonth inactiveFrom =
                entity.getInactiveFrom() == null ? null : YearMonth.from(entity.getInactiveFrom());
        return new Surcharge(
                new SurchargeId(entity.getId()),
                new GroupId(entity.getGroupId()),
                entity.getName(),
                entity.isRecurring(),
                YearMonth.from(entity.getFirstMonth()),
                inactiveFrom,
                new PriceSchedule(entries),
                entity.getExemptMembers());
    }

    public static SurchargeJpaEntity toEntity(Surcharge surcharge) {
        List<SurchargePriceJpaEmbeddable> prices = surcharge.amount().entries().stream()
                .map(entry -> new SurchargePriceJpaEmbeddable(
                        entry.effectiveFrom().atDay(1), entry.amount().amount()))
                .toList();
        return new SurchargeJpaEntity(
                surcharge.id().value(),
                surcharge.groupId().value(),
                surcharge.name(),
                surcharge.recurring(),
                surcharge.firstMonth().atDay(1),
                surcharge.inactiveFrom() == null ? null : surcharge.inactiveFrom().atDay(1),
                prices,
                surcharge.exemptMembers());
    }
}
