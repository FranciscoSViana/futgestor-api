package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.LoadMembershipPort;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.domain.exception.NotGroupManagerException;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ManagerAccessService implements ManagerAccess {

    private final LoadUserPort loadUserPort;
    private final LoadMembershipPort loadMembershipPort;

    public ManagerAccessService(LoadUserPort loadUserPort, LoadMembershipPort loadMembershipPort) {
        this.loadUserPort = loadUserPort;
        this.loadMembershipPort = loadMembershipPort;
    }

    @Override
    public void requireManager(String username, GroupId groupId) {
        if (!isManager(username, groupId)) {
            throw new NotGroupManagerException();
        }
    }

    @Override
    public boolean isManager(String username, GroupId groupId) { // NOVO
        return loadUserPort.findByEmail(new Email(username))
                .flatMap(user -> loadMembershipPort.find(user.id(), groupId))
                .filter(GroupMembership::active)
                .filter(GroupMembership::canManageGroup)
                .isPresent();
    }
}
