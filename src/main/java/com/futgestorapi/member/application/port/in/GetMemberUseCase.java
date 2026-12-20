package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;

public interface GetMemberUseCase {

    MemberResult execute(GroupId groupId, MemberId memberId);
}
