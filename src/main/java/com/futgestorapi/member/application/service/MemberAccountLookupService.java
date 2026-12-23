package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.MemberAccountLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Implementa o contrato usado pela recuperação de senha da identidade, sem que identidade e membros se conheçam.
 */
@Service
@Transactional(readOnly = true)
public class MemberAccountLookupService implements MemberAccountLookup {

    private final LoadMemberPort loadMemberPort;

    public MemberAccountLookupService(LoadMemberPort loadMemberPort) {
        this.loadMemberPort = loadMemberPort;
    }

    @Override
    public Optional<UUID> findLinkedUserId(GroupId groupId, UUID memberId) {
        Member member = loadMemberPort.findByIdAndGroup(new MemberId(memberId), groupId)
                .orElseThrow(MemberNotFoundException::new);
        return Optional.ofNullable(member.linkedUserId());
    }
}
