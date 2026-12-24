package com.futgestorapi.member.adapter.out.persistence;

import com.futgestorapi.member.application.port.out.ListMembersPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.BillableMemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Entrega à cobrança a visão mínima dos membros do grupo, sem expor o modelo do cadastro.
 */
@Component
class MemberBillingLookupPersistenceAdapter implements BillableMemberLookup {

    private final ListMembersPort listMembers;

    MemberBillingLookupPersistenceAdapter(ListMembersPort listMembers) {
        this.listMembers = listMembers;
    }

    @Override
    public List<BillableMember> findAllOf(GroupId groupId) {
        return listMembers.findByGroup(groupId).stream()
                .map(MemberBillingLookupPersistenceAdapter::toBillable)
                .toList();
    }

    private static BillableMember toBillable(Member member) {
        return new BillableMember(
                member.id().value(),
                member.joinedOn(),
                member.position() == MemberPosition.GOALKEEPER,
                toBillableStatus(member.status()));
    }

    private static BillableMemberStatus toBillableStatus(MemberStatus status) {
        return switch (status) {
            case ACTIVE -> BillableMemberStatus.ACTIVE;
            case ON_LEAVE -> BillableMemberStatus.ON_LEAVE;
            case INACTIVE -> BillableMemberStatus.INACTIVE;
        };
    }
}
