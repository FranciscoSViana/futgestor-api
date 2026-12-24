package com.futgestorapi.plan.adapter.out.persistence.repository;

import com.futgestorapi.plan.adapter.out.persistence.entity.MemberFeeExemptionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemberFeeExemptionJpaRepository extends JpaRepository<MemberFeeExemptionJpaEntity, UUID> {

    Optional<MemberFeeExemptionJpaEntity> findByIdAndGroupId(UUID id, UUID groupId);

    List<MemberFeeExemptionJpaEntity> findByGroupIdOrderByFromMonthAsc(UUID groupId);
}
