package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.in.GetMyMemberUseCase;
import com.futgestorapi.member.application.port.out.LoadMemberByUserPort;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.exception.MemberNotLinkedException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.UserIdLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GetMyMemberService implements GetMyMemberUseCase {

    private final UserIdLookup userIdLookup;
    private final LoadMemberByUserPort loadMemberByUserPort;

    public GetMyMemberService(UserIdLookup userIdLookup, LoadMemberByUserPort loadMemberByUserPort) {
        this.userIdLookup = userIdLookup;
        this.loadMemberByUserPort = loadMemberByUserPort;
    }

    @Override
    public MemberResult execute(GroupId groupId, String username) {
        return userIdLookup.findUserId(username)
                .flatMap(userId -> loadMemberByUserPort.findByGroupAndUser(groupId, userId))
                .map(MemberResult::from)
                .orElseThrow(MemberNotLinkedException::new);
    }
}
