package com.futgestorapi.group.adapter.out.persistence.repository;

import com.futgestorapi.group.adapter.out.persistence.entity.FootballGroupJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection; // NOVO
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FootballGroupJpaRepository extends JpaRepository<FootballGroupJpaEntity, UUID> {

    Optional<FootballGroupJpaEntity> findBySlugAndActiveTrue(String slug);

    boolean existsBySlug(String slug); // NOVO

    List<FootballGroupJpaEntity> findByIdInAndActiveTrue(Collection<UUID> ids); // NOVO

    @Query("select g.id from FootballGroupJpaEntity g where g.active = true order by g.id")
    List<UUID> findActiveIds();
}
