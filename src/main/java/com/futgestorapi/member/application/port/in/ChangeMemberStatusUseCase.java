package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.command.ChangeMemberStatusCommand;
import com.futgestorapi.member.application.result.MemberResult;

public interface ChangeMemberStatusUseCase {

    MemberResult execute(ChangeMemberStatusCommand command);
}
