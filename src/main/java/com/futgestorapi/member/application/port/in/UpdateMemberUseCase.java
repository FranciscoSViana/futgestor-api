package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.command.UpdateMemberCommand;
import com.futgestorapi.member.application.result.MemberResult;

public interface UpdateMemberUseCase {

    MemberResult execute(UpdateMemberCommand command);
}
