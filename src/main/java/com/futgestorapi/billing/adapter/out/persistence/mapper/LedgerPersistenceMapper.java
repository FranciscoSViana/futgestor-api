package com.futgestorapi.billing.adapter.out.persistence.mapper;

import com.futgestorapi.billing.adapter.out.persistence.entity.LedgerEntryJpaEntity;
import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.LedgerEntryId;
import com.futgestorapi.billing.domain.model.LedgerEntryKind;
import com.futgestorapi.billing.domain.model.PaymentMethod;
import com.futgestorapi.shared.domain.model.GroupId;

public final class LedgerPersistenceMapper {

    private LedgerPersistenceMapper() {
    }

    public static LedgerEntryJpaEntity toEntity(LedgerEntry entry) {
        return new LedgerEntryJpaEntity(
                entry.id().value(), entry.groupId().value(), entry.memberId(), entry.chargeId(),
                entry.kind().name(), entry.amount(), entry.occurredOn(), entry.method().name(), entry.note(),
                entry.reversesEntryId(), entry.recordedBy(), entry.recordedAt());
    }

    public static LedgerEntry toDomain(LedgerEntryJpaEntity entity) {
        return new LedgerEntry(
                new LedgerEntryId(entity.getId()), new GroupId(entity.getGroupId()), entity.getMemberId(),
                entity.getChargeId(), LedgerEntryKind.valueOf(entity.getKind()), entity.getAmount(),
                entity.getOccurredOn(), PaymentMethod.valueOf(entity.getMethod()), entity.getNote(),
                entity.getReversesEntryId(), entity.getRecordedBy(), entity.getRecordedAt());
    }
}
