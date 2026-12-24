package com.futgestorapi.billing.adapter.out.persistence.repository;

import com.futgestorapi.billing.adapter.out.persistence.entity.LedgerEntryJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant; // NOVO
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LedgerEntryJpaRepository extends JpaRepository<LedgerEntryJpaEntity, UUID> {

    List<LedgerEntryJpaEntity> findByGroupIdAndMemberIdOrderByOccurredOnDescRecordedAtDesc(
            UUID groupId, UUID memberId);

    Optional<LedgerEntryJpaEntity> findByIdAndGroupId(UUID id, UUID groupId);

    boolean existsByReversesEntryId(UUID reversesEntryId);

    List<LedgerEntryJpaEntity> findByGroupIdAndRecordedAtGreaterThanEqualAndRecordedAtLessThan( // NOVO
                                                                                                UUID groupId, Instant from, Instant to); // NOVO
}
