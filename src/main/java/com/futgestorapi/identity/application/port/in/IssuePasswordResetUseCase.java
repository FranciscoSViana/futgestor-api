package com.futgestorapi.identity.application.port.in;

import com.futgestorapi.identity.application.command.IssuePasswordResetCommand;
import com.futgestorapi.identity.application.result.PasswordResetIssuedResult;

public interface IssuePasswordResetUseCase {

    PasswordResetIssuedResult execute(IssuePasswordResetCommand command);
}
