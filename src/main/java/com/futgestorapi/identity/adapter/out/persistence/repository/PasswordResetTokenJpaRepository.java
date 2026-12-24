package com.futgestorapi.identity.adapter.out.persistence.repository;

import com.futgestorapi.identity.adapter.out.persistence.entity.PasswordResetTokenJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenJpaRepository extends JpaRepository<PasswordResetTokenJpaEntity, UUID> {

    Optional<PasswordResetTokenJpaEntity> findByTokenHash(String tokenHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update PasswordResetTokenJpaEntity t
               set t.usedAt = :now
             where t.userId = :userId
               and t.usedAt is null
            """)
    int invalidatePending(@Param("userId") UUID userId, @Param("now") Instant now);

    // NOVO
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PasswordResetTokenJpaEntity t where t.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
