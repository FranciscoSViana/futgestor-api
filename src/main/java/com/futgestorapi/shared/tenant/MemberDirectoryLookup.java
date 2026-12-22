package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;

import java.util.List;

/**
 * Nome de todos os membros de um grupo (de qualquer status). Implementado pelo módulo de membros.
 */
public interface MemberDirectoryLookup {

    List<MemberName> findAllOf(GroupId groupId);
}
