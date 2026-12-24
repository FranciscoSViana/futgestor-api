package com.futgestorapi.plan.adapter.out.persistence.repository;

import com.futgestorapi.plan.adapter.out.persistence.entity.SurchargeJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SurchargeJpaRepository extends JpaRepository<SurchargeJpaEntity, UUID> {

    Optional<SurchargeJpaEntity> findByIdAndGroupId(UUID id, UUID groupId);

    List<SurchargeJpaEntity> findByGroupIdOrderByFirstMonthAscNameAsc(UUID groupId);
}
