package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;
import java.util.UUID;

/**
 * Qual conta de login está ligada a um cadastro de membro. Quem pergunta é a identidade (recuperação de senha);
 * quem implementa é o módulo de membros.
 */
public interface MemberAccountLookup {

    /**
     * Vazio quando o cadastro existe mas ainda não tem conta. Lança 404 quando o cadastro não existe no grupo.
     */
    Optional<UUID> findLinkedUserId(GroupId groupId, UUID memberId);
}
