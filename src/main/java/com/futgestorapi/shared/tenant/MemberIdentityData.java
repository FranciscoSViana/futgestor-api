package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberIdentitySnapshot;

import java.util.UUID;

/**
 * Dados de identidade de um membro (LGPD). Quem pergunta é o módulo de membros; quem implementa é a identidade.
 */
public interface MemberIdentityData {

    /**
     * E-mail da conta vinculada (nulo se não houver) e convites feitos para este cadastro.
     */
    MemberIdentitySnapshot snapshotOf(GroupId groupId, UUID memberId, UUID linkedUserId);

    /**
     * Troca nome e e-mail dos convites do cadastro por valores genéricos e revoga os que ainda estavam pendentes.
     * A conta de login em si não é alterada: a pessoa pode ter acesso a outros grupos.
     */
    void anonymizeInvitations(GroupId groupId, UUID memberId);
}
