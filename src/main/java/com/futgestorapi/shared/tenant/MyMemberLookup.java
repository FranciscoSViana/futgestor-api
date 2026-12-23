package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;
import java.util.UUID;

/**
 * Descobre qual cadastro de membro pertence ao usuário da sessão, dentro de um grupo.
 * Quem pergunta é a cobrança; quem implementa é o módulo de membros.
 */
public interface MyMemberLookup {

    /**
     * Vazio quando a conta ainda não está vinculada a um cadastro neste grupo.
     */
    Optional<UUID> findMemberId(GroupId groupId, String username);
}
