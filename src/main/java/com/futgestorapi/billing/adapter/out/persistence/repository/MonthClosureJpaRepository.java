package com.futgestorapi.billing.adapter.out.persistence.repository;

import com.futgestorapi.billing.adapter.out.persistence.entity.MonthClosureJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MonthClosureJpaRepository extends JpaRepository<MonthClosureJpaEntity, UUID> {

    Optional<MonthClosureJpaEntity> findByGroupIdAndReferenceMonth(UUID groupId, String referenceMonth);

    List<MonthClosureJpaEntity> findByGroupId(UUID groupId);
}
