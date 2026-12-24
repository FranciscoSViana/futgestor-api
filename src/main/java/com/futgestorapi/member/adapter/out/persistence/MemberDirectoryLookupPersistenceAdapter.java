package com.futgestorapi.member.adapter.out.persistence;

import com.futgestorapi.member.application.port.out.ListMembersPort;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Entrega a outros módulos só id e nome dos membros do grupo, sem expor o modelo do cadastro.
 */
@Component
class MemberDirectoryLookupPersistenceAdapter implements MemberDirectoryLookup {

    private final ListMembersPort listMembers;

    MemberDirectoryLookupPersistenceAdapter(ListMembersPort listMembers) {
        this.listMembers = listMembers;
    }

    @Override
    public List<MemberName> findAllOf(GroupId groupId) {
        return listMembers.findByGroup(groupId).stream()
                .map(member -> new MemberName(member.id().value(), member.fullName()))
                .toList();
    }
}
