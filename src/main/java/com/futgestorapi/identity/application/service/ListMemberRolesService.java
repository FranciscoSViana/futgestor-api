package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.ListMemberRolesCommand;
import com.futgestorapi.identity.application.port.in.ListMemberRolesUseCase;
import com.futgestorapi.identity.application.port.out.LoadGroupMembershipsPort;
import com.futgestorapi.identity.application.result.MemberRoleResult;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.shared.tenant.LinkedAccountsLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ListMemberRolesService implements ListMemberRolesUseCase {

    private final ManagerAccess managerAccess;
    private final LinkedAccountsLookup linkedAccountsLookup;
    private final LoadGroupMembershipsPort loadGroupMembershipsPort;

    public ListMemberRolesService(
            ManagerAccess managerAccess,
            LinkedAccountsLookup linkedAccountsLookup,
            LoadGroupMembershipsPort loadGroupMembershipsPort) {
        this.managerAccess = managerAccess;
        this.linkedAccountsLookup = linkedAccountsLookup;
        this.loadGroupMembershipsPort = loadGroupMembershipsPort;
    }

    @Override
    public List<MemberRoleResult> execute(ListMemberRolesCommand command) {
        managerAccess.requireManager(command.requesterEmail(), command.groupId());

        Map<UUID, GroupRole> roleByUser = new HashMap<>();
        for (GroupMembership membership : loadGroupMembershipsPort.findActiveByGroup(command.groupId())) {
            roleByUser.put(membership.userId().value(), membership.role());
        }
        return linkedAccountsLookup.findLinkedUserIdsByMember(command.groupId()).entrySet().stream()
                .filter(entry -> roleByUser.containsKey(entry.getValue()))
                .map(entry -> new MemberRoleResult(entry.getKey(), roleByUser.get(entry.getValue())))
                .toList();
    }
}
