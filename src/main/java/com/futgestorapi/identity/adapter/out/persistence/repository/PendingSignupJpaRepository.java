package com.futgestorapi.identity.adapter.out.persistence.repository;

import com.futgestorapi.identity.adapter.out.persistence.entity.PendingSignupJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PendingSignupJpaRepository extends JpaRepository<PendingSignupJpaEntity, UUID> {

    Optional<PendingSignupJpaEntity> findByTokenHash(String tokenHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PendingSignupJpaEntity s where s.email = :email and s.confirmedAt is null")
    int deleteUnconfirmedByEmail(@Param("email") String email);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PendingSignupJpaEntity s where s.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
