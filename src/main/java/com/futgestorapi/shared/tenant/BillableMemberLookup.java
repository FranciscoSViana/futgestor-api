package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

/**
 * Contrato entre cobrança e membros. Quem implementa é o módulo de membros (passo 4.3).
 */
public interface BillableMemberLookup {

    /**
     * Todos os membros do grupo, de qualquer situação.
     */
    List<BillableMember> findAllOf(GroupId groupId);
}
