package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.out.ListMembersPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.LinkedAccountsLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class LinkedAccountsLookupService implements LinkedAccountsLookup {

    private final ListMembersPort listMembersPort;

    public LinkedAccountsLookupService(ListMembersPort listMembersPort) {
        this.listMembersPort = listMembersPort;
    }

    @Override
    public Map<UUID, UUID> findLinkedUserIdsByMember(GroupId groupId) {
        Map<UUID, UUID> linked = new HashMap<>();
        for (Member member : listMembersPort.findByGroup(groupId)) {
            if (member.hasLogin()) {
                linked.put(member.id().value(), member.linkedUserId());
            }
        }
        return linked;
    }
}
