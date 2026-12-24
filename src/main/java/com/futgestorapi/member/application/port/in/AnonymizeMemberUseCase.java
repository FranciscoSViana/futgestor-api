package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.command.AnonymizeMemberCommand;
import com.futgestorapi.member.application.result.AnonymizeMemberResult;

public interface AnonymizeMemberUseCase {

    /**
     * Só o gestor, e só com o nome do membro digitado corretamente. Não tem volta.
     */
    AnonymizeMemberResult execute(AnonymizeMemberCommand command);
}
