package com.futgestorapi.member.application.port.out;

import com.futgestorapi.member.domain.model.Member;

public interface SaveMemberPort {

    Member save(Member member);
}
