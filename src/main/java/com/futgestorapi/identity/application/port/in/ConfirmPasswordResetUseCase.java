package com.futgestorapi.identity.application.port.in;

import com.futgestorapi.identity.application.command.ConfirmPasswordResetCommand;

public interface ConfirmPasswordResetUseCase {

    void execute(ConfirmPasswordResetCommand command);
}
