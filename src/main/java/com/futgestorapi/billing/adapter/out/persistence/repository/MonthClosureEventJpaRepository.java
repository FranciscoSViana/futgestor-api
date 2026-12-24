package com.futgestorapi.billing.adapter.out.persistence.repository;

import com.futgestorapi.billing.adapter.out.persistence.entity.MonthClosureEventJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MonthClosureEventJpaRepository extends JpaRepository<MonthClosureEventJpaEntity, UUID> {

    List<MonthClosureEventJpaEntity> findByGroupIdOrderByPerformedAtDesc(UUID groupId);
}
