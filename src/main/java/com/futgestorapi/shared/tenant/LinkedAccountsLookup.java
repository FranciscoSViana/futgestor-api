package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Map;
import java.util.UUID;

/**
 * Quais cadastros de membro do grupo já têm conta de login (cadastro -> conta). Quem pergunta é a identidade (papéis
 * do grupo); quem implementa é o módulo de membros.
 */
public interface LinkedAccountsLookup {

    /**
     * Só entram os cadastros com conta. A chave é o id do cadastro, o valor é o id da conta.
     */
    Map<UUID, UUID> findLinkedUserIdsByMember(GroupId groupId);
}
