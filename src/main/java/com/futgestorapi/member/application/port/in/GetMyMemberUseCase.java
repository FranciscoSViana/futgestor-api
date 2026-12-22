package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.shared.domain.model.GroupId;

public interface GetMyMemberUseCase {

    /**
     * Cadastro do usuário logado no grupo, ou 404 MEMBER_NOT_LINKED se a conta não estiver vinculada.
     */
    MemberResult execute(GroupId groupId, String username);
}
