package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

public interface LoadGroupMembershipsPort {

    /**
     * Vínculos ativos de um grupo (gestores e membros).
     */
    List<GroupMembership> findActiveByGroup(GroupId groupId);
}
