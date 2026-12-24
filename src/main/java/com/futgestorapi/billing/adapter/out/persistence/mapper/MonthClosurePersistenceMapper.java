package com.futgestorapi.billing.adapter.out.persistence.mapper;

import com.futgestorapi.billing.adapter.out.persistence.entity.MonthClosureEventJpaEntity;
import com.futgestorapi.billing.adapter.out.persistence.entity.MonthClosureJpaEntity;
import com.futgestorapi.billing.domain.model.MonthClosure;
import com.futgestorapi.billing.domain.model.MonthClosureAction;
import com.futgestorapi.billing.domain.model.MonthClosureEvent;
import com.futgestorapi.billing.domain.model.MonthClosureStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.UUID;

@Component
public class MonthClosurePersistenceMapper {

    public MonthClosure toClosure(MonthClosureJpaEntity entity) {
        return new MonthClosure(
                new GroupId(entity.getGroupId()), YearMonth.parse(entity.getReferenceMonth()),
                MonthClosureStatus.valueOf(entity.getStatus()), entity.getChangedAt(), entity.getChangedBy(),
                entity.getReason());
    }

    public MonthClosureJpaEntity toClosureEntity(MonthClosure closure) {
        return new MonthClosureJpaEntity(
                UUID.randomUUID(), closure.groupId().value(), closure.month().toString(), closure.status().name(),
                closure.changedAt(), closure.changedBy(), closure.reason());
    }

    public MonthClosureEvent toEvent(MonthClosureEventJpaEntity entity) {
        return new MonthClosureEvent(
                entity.getId(), new GroupId(entity.getGroupId()), YearMonth.parse(entity.getReferenceMonth()),
                MonthClosureAction.valueOf(entity.getAction()), entity.getReason(), entity.getPerformedBy(),
                entity.getPerformedAt());
    }

    public MonthClosureEventJpaEntity toEventEntity(MonthClosureEvent event) {
        return new MonthClosureEventJpaEntity(
                event.id(), event.groupId().value(), event.month().toString(), event.action().name(),
                event.reason(), event.performedBy(), event.performedAt());
    }
}
