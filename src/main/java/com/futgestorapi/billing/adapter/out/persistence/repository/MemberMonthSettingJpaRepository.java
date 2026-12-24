package com.futgestorapi.billing.adapter.out.persistence.repository;

import com.futgestorapi.billing.adapter.out.persistence.entity.MemberMonthSettingJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemberMonthSettingJpaRepository extends JpaRepository<MemberMonthSettingJpaEntity, UUID> {

    List<MemberMonthSettingJpaEntity> findByGroupIdAndReferenceMonth(UUID groupId, LocalDate referenceMonth);

    Optional<MemberMonthSettingJpaEntity> findByGroupIdAndMemberIdAndReferenceMonth(
            UUID groupId, UUID memberId, LocalDate referenceMonth);
}
