package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.in.ListMembersUseCase;
import com.futgestorapi.member.application.port.out.ListMembersPort;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ListMembersService implements ListMembersUseCase {

    private final ListMembersPort listMembersPort;

    public ListMembersService(ListMembersPort listMembersPort) {
        this.listMembersPort = listMembersPort;
    }

    @Override
    public List<MemberResult> execute(GroupId groupId, MemberStatus status) {
        List<Member> members = status == null
                ? listMembersPort.findByGroup(groupId)
                : listMembersPort.findByGroupAndStatus(groupId, status);
        return members.stream().map(MemberResult::from).toList();
    }
}
