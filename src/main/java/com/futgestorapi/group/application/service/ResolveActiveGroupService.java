package com.futgestorapi.group.application.service;

import com.futgestorapi.group.application.port.out.LoadGroupPort;
import com.futgestorapi.group.domain.model.FootballGroup;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ActiveGroupLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ResolveActiveGroupService implements ActiveGroupLookup {

    private final LoadGroupPort loadGroupPort;

    public ResolveActiveGroupService(LoadGroupPort loadGroupPort) {
        this.loadGroupPort = loadGroupPort;
    }

    @Override
    public Optional<GroupId> findActiveGroupId(String slug) {
        return loadGroupPort.findActiveBySlug(slug).map(FootballGroup::id);
    }
}
