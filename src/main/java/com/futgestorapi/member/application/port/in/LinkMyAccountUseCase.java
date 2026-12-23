package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.command.LinkMyAccountCommand;
import com.futgestorapi.member.application.result.MemberResult;

public interface LinkMyAccountUseCase {

    MemberResult execute(LinkMyAccountCommand command);
}
