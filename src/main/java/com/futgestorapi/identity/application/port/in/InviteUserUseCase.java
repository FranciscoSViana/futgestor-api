package com.futgestorapi.identity.application.port.in;

import com.futgestorapi.identity.application.command.InviteUserCommand;
import com.futgestorapi.identity.application.result.InvitationIssuedResult;

public interface InviteUserUseCase {

    InvitationIssuedResult execute(InviteUserCommand command);
}
