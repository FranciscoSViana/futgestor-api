package com.futgestorapi.event.adapter.out.persistence.repository;

import com.futgestorapi.event.adapter.out.persistence.entity.EventJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventJpaRepository extends JpaRepository<EventJpaEntity, UUID> {

    Optional<EventJpaEntity> findByIdAndGroupId(UUID id, UUID groupId);

    List<EventJpaEntity> findByGroupIdOrderByEventDateDesc(UUID groupId);
}
