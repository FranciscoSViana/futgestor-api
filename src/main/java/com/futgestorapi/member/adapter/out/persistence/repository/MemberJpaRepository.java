package com.futgestorapi.member.adapter.out.persistence.repository;

import com.futgestorapi.member.adapter.out.persistence.entity.MemberJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemberJpaRepository extends JpaRepository<MemberJpaEntity, UUID> {

    Optional<MemberJpaEntity> findByIdAndGroupId(UUID id, UUID groupId);

    List<MemberJpaEntity> findByGroupIdOrderByFullNameAsc(UUID groupId);

    List<MemberJpaEntity> findByGroupIdAndStatusOrderByFullNameAsc(UUID groupId, String status);

    Optional<MemberJpaEntity> findByGroupIdAndLinkedUserId(UUID groupId, UUID linkedUserId); // NOVO
}
