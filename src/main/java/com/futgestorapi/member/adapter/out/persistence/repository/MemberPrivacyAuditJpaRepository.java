package com.futgestorapi.member.adapter.out.persistence.repository;

import com.futgestorapi.member.adapter.out.persistence.entity.MemberPrivacyAuditJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MemberPrivacyAuditJpaRepository extends JpaRepository<MemberPrivacyAuditJpaEntity, UUID> {

    List<MemberPrivacyAuditJpaEntity> findTop200ByGroupIdOrderByPerformedAtDesc(UUID groupId);
}
