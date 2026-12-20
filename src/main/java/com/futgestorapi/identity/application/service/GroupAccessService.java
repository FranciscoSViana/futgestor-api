package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.LoadMembershipPort;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ActiveGroupLookup;
import com.futgestorapi.shared.tenant.TenantAccess;
import com.futgestorapi.shared.tenant.TenantAccessResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class GroupAccessService implements TenantAccessResolver {

    private final ActiveGroupLookup activeGroupLookup;
    private final LoadUserPort loadUserPort;
    private final LoadMembershipPort loadMembershipPort;

    public GroupAccessService(
            ActiveGroupLookup activeGroupLookup,
            LoadUserPort loadUserPort,
            LoadMembershipPort loadMembershipPort) {
        this.activeGroupLookup = activeGroupLookup;
        this.loadUserPort = loadUserPort;
        this.loadMembershipPort = loadMembershipPort;
    }

    @Override
    public TenantAccess resolve(String username, String groupSlug) {
        Optional<GroupId> group = activeGroupLookup.findActiveGroupId(groupSlug);
        if (group.isEmpty()) {
            return TenantAccess.groupNotFound();
        }
        Optional<UserAccount> user = loadUserPort.findByEmail(new Email(username));
        if (user.isEmpty()) {
            return TenantAccess.notAMember();
        }
        boolean activeMember = loadMembershipPort.find(user.get().id(), group.get())
                .filter(GroupMembership::active)
                .isPresent();
        return activeMember ? TenantAccess.granted(group.get()) : TenantAccess.notAMember();
    }
}
