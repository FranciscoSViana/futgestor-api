package com.futgestorapi.identity.adapter.out.persistence.repository;

import com.futgestorapi.identity.adapter.out.persistence.entity.InvitationJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying; // NOVO
import org.springframework.data.jpa.repository.Query; // NOVO
import org.springframework.data.repository.query.Param; // NOVO

import java.util.List; // NOVO
import java.util.Optional;
import java.util.UUID;

public interface InvitationJpaRepository extends JpaRepository<InvitationJpaEntity, UUID> {

    Optional<InvitationJpaEntity> findByTokenHash(String tokenHash);

    List<InvitationJpaEntity> findByGroupIdAndMemberIdOrderByCreatedAtAsc(UUID groupId, UUID memberId); // NOVO

    /**
     * LGPD: troca nome e e-mail por valores genéricos (o e-mail segue minúsculo e único por convite) e revoga os
     * convites que ainda estavam pendentes, para que ninguém aceite um convite em nome de quem foi anonimizado.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true) // NOVO
    @Query(value = """
            UPDATE invitation
               SET email = 'anonimizado-' || CAST(id AS text) || '@anonimizado.invalid',
                   full_name = 'Membro anonimizado',
                   status = CASE WHEN status = 'PENDING' THEN 'REVOKED' ELSE status END
             WHERE group_id = :groupId AND member_id = :memberId
            """, nativeQuery = true) // NOVO
    int anonymizeByMember(@Param("groupId") UUID groupId, @Param("memberId") UUID memberId); // NOVO
}
