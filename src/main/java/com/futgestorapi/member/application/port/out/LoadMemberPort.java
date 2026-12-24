package com.futgestorapi.member.application.port.out;

import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadMemberPort {

    /**
     * Sempre filtrado pelo grupo: membro de outro grupo equivale a inexistente.
     */
    Optional<Member> findByIdAndGroup(MemberId id, GroupId groupId);
}
