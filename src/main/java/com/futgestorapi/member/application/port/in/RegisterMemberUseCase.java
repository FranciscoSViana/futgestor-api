package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.command.RegisterMemberCommand;
import com.futgestorapi.member.application.result.MemberResult;

public interface RegisterMemberUseCase {

    MemberResult execute(RegisterMemberCommand command);
}
