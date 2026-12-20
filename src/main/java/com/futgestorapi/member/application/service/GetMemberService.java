package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.in.GetMemberUseCase;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GetMemberService implements GetMemberUseCase {

    private final LoadMemberPort loadMemberPort;

    public GetMemberService(LoadMemberPort loadMemberPort) {
        this.loadMemberPort = loadMemberPort;
    }

    @Override
    public MemberResult execute(GroupId groupId, MemberId memberId) {
        return loadMemberPort.findByIdAndGroup(memberId, groupId)
                .map(MemberResult::from)
                .orElseThrow(MemberNotFoundException::new);
    }
}
