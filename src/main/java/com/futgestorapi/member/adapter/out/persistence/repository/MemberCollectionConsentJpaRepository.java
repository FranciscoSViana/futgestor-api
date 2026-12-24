package com.futgestorapi.member.adapter.out.persistence.repository;

import com.futgestorapi.member.adapter.out.persistence.entity.MemberCollectionConsentJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MemberCollectionConsentJpaRepository extends JpaRepository<MemberCollectionConsentJpaEntity, UUID> {

    List<MemberCollectionConsentJpaEntity> findByGroupIdAndWhatsappTrue(UUID groupId);
}
