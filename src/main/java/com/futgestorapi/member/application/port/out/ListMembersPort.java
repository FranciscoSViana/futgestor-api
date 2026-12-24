package com.futgestorapi.member.application.port.out;

import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

public interface ListMembersPort {

    /**
     * Ordenado por nome.
     */
    List<Member> findByGroup(GroupId groupId);

    /**
     * Ordenado por nome.
     */
    List<Member> findByGroupAndStatus(GroupId groupId, MemberStatus status);
}
