package com.futgestorapi.identity.application.port.in;

import com.futgestorapi.identity.application.command.ConfirmSignupCommand;
import com.futgestorapi.identity.application.result.ConfirmSignupResult;

public interface ConfirmSignupUseCase {

    /**
     * Confirma o e-mail e cria, numa única transação, o grupo, a conta ativa e o vínculo de gestor.
     */
    ConfirmSignupResult execute(ConfirmSignupCommand command);
}
