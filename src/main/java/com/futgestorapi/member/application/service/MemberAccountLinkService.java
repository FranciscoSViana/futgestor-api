package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.exception.MemberAlreadyLinkedException;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.MemberAccountLinker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Implementa o contrato usado pelos convites da identidade, sem que identidade e membros se conheçam.
 */
@Service
@Transactional
public class MemberAccountLinkService implements MemberAccountLinker {

    private final LoadMemberPort loadMemberPort;
    private final SaveMemberPort saveMemberPort;

    public MemberAccountLinkService(LoadMemberPort loadMemberPort, SaveMemberPort saveMemberPort) {
        this.loadMemberPort = loadMemberPort;
        this.saveMemberPort = saveMemberPort;
    }

    @Override
    public void requireLinkable(GroupId groupId, UUID memberId) {
        if (load(groupId, memberId).hasLogin()) {
            throw new MemberAlreadyLinkedException();
        }
    }

    @Override
    public void link(GroupId groupId, UUID memberId, UUID userId) {
        saveMemberPort.save(load(groupId, memberId).linkToUser(userId));
    }

    private Member load(GroupId groupId, UUID memberId) {
        return loadMemberPort.findByIdAndGroup(new MemberId(memberId), groupId)
                .orElseThrow(MemberNotFoundException::new);
    }
}
