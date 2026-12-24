package com.futgestorapi.identity.adapter.out.persistence.repository;

import com.futgestorapi.identity.adapter.out.persistence.entity.GroupMembershipJpaEntity;
import com.futgestorapi.identity.domain.model.GroupRole; // NOVO
import jakarta.persistence.LockModeType; // NOVO
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock; // NOVO
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GroupMembershipJpaRepository extends JpaRepository<GroupMembershipJpaEntity, UUID> {

    Optional<GroupMembershipJpaEntity> findByUserIdAndGroupId(UUID userId, UUID groupId);

    @Query("""
            select count(m) > 0
            from GroupMembershipJpaEntity m, UserAccountJpaEntity u
            where m.userId = u.id
              and m.groupId = :groupId
              and m.active = true
              and u.email = :email
            """)
    boolean existsActiveMemberWithEmail(@Param("groupId") UUID groupId, @Param("email") String email);

    List<GroupMembershipJpaEntity> findByUserIdAndActiveTrue(UUID userId);

    List<GroupMembershipJpaEntity> findByGroupIdAndActiveTrue(UUID groupId); // NOVO

    /** Trava as linhas dos gestores ativos até o fim da transação, para duas trocas de papel não se atropelarem. */ // NOVO
    @Lock(LockModeType.PESSIMISTIC_WRITE) // NOVO
    @Query("""
            select m from GroupMembershipJpaEntity m
            where m.groupId = :groupId and m.active = true and m.role = :role
            """)
    List<GroupMembershipJpaEntity> lockActiveByGroupAndRole(@Param("groupId") UUID groupId, @Param("role") GroupRole role); // NOVO
}
