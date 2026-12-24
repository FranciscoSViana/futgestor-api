package com.futgestorapi.billing.adapter.out.persistence.mapper;

import com.futgestorapi.billing.adapter.out.persistence.entity.ChargeJpaEntity;
import com.futgestorapi.billing.adapter.out.persistence.entity.ChargeLineJpaEmbeddable;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeId;
import com.futgestorapi.billing.domain.model.ChargeKind;
import com.futgestorapi.billing.domain.model.ChargeLine;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.List;

@Component
public class ChargePersistenceMapper {

    public ChargeJpaEntity toEntity(Charge charge) {
        List<ChargeLineJpaEmbeddable> lines = charge.lines().stream()
                .map(line -> new ChargeLineJpaEmbeddable(
                        line.kind().name(), line.description(), line.sourceId(), line.amount()))
                .toList();
        return new ChargeJpaEntity(
                charge.id().value(),
                charge.groupId().value(),
                charge.memberId(),
                charge.month().atDay(1),
                charge.dueDate(),
                charge.paidAmount(),
                charge.cancelled(),
                charge.adjustsChargeId() == null ? null : charge.adjustsChargeId().value(),
                charge.eventId(), // NOVO
                lines);
    }

    public Charge toDomain(ChargeJpaEntity entity) {
        List<ChargeLine> lines = entity.getLines().stream()
                .map(line -> new ChargeLine(
                        ChargeKind.valueOf(line.getKind()), line.getDescription(), line.getSourceId(), line.getAmount()))
                .toList();
        return new Charge(
                new ChargeId(entity.getId()),
                new GroupId(entity.getGroupId()),
                entity.getMemberId(),
                YearMonth.from(entity.getReferenceMonth()),
                entity.getDueDate(),
                lines,
                entity.getPaidAmount(),
                entity.isCancelled(),
                entity.getAdjustsChargeId() == null ? null : new ChargeId(entity.getAdjustsChargeId()),
                entity.getEventId()); // NOVO
    }
}
