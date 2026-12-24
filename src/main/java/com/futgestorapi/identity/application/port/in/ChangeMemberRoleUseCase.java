package com.futgestorapi.identity.application.port.in;

import com.futgestorapi.identity.application.command.ChangeMemberRoleCommand;
import com.futgestorapi.identity.application.result.MemberRoleResult;

public interface ChangeMemberRoleUseCase {

    /**
     * Promove a gestor ou rebaixa a membro. Repetir o papel atual não muda nada. Rebaixar o último gestor é recusado.
     */
    MemberRoleResult execute(ChangeMemberRoleCommand command);
}
