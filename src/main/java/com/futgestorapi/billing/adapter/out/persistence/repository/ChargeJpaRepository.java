package com.futgestorapi.billing.adapter.out.persistence.repository;

import com.futgestorapi.billing.adapter.out.persistence.entity.ChargeJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChargeJpaRepository extends JpaRepository<ChargeJpaEntity, UUID> {

    Optional<ChargeJpaEntity> findByIdAndGroupId(UUID id, UUID groupId);

    List<ChargeJpaEntity> findByGroupIdAndReferenceMonth(UUID groupId, LocalDate referenceMonth);

    List<ChargeJpaEntity> findByGroupIdAndMemberIdOrderByReferenceMonthDesc(UUID groupId, UUID memberId);

    List<ChargeJpaEntity> findByGroupIdAndEventId(UUID groupId, UUID eventId);

    List<ChargeJpaEntity> findByGroupIdAndCancelledFalseAndDueDateBefore(UUID groupId, LocalDate date); // NOVO

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ChargeJpaEntity c where c.id = :id and c.groupId = :groupId")
    Optional<ChargeJpaEntity> findForUpdate(@Param("id") UUID id, @Param("groupId") UUID groupId);
}
