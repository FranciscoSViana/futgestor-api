package com.futgestorapi.member.application.port.out;

import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;
import java.util.UUID;

public interface LoadMemberByUserPort {

    /**
     * Cadastro vinculado a esta conta, dentro deste grupo.
     */
    Optional<Member> findByGroupAndUser(GroupId groupId, UUID userId);
}
