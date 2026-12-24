package com.futgestorapi.venue.adapter.out.persistence.repository;

import com.futgestorapi.venue.adapter.out.persistence.entity.VenueJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VenueJpaRepository extends JpaRepository<VenueJpaEntity, UUID> {

    Optional<VenueJpaEntity> findByIdAndGroupId(UUID id, UUID groupId);

    List<VenueJpaEntity> findByGroupIdOrderByNameAsc(UUID groupId);
}
