package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

public interface ListMembersUseCase {

    /**
     * {@code status} nulo lista todos os membros do grupo.
     */
    List<MemberResult> execute(GroupId groupId, MemberStatus status);
}
