package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.UUID;

/**
 * Liga uma conta de login ao cadastro de um membro. Quem usa é a identidade (convites); quem implementa
 * é o módulo de membros.
 */
public interface MemberAccountLinker {

    /**
     * Confere, antes de emitir o convite, que o cadastro existe no grupo e ainda não tem conta.
     * Lança 404 (não existe no grupo) ou 409 (já vinculado).
     */
    void requireLinkable(GroupId groupId, UUID memberId);

    /**
     * Vincula a conta ao cadastro (ao aceitar o convite).
     */
    void link(GroupId groupId, UUID memberId, UUID userId);
}
