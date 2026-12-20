package com.futgestorapi.identity.application.port.in;

import com.futgestorapi.identity.application.command.AcceptInvitationCommand;
import com.futgestorapi.identity.application.result.AcceptInvitationResult;

public interface AcceptInvitationUseCase {

    AcceptInvitationResult execute(AcceptInvitationCommand command);
}
