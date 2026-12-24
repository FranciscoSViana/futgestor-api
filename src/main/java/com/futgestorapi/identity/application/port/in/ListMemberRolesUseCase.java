package com.futgestorapi.identity.application.port.in;

import com.futgestorapi.identity.application.command.ListMemberRolesCommand;
import com.futgestorapi.identity.application.result.MemberRoleResult;

import java.util.List;

public interface ListMemberRolesUseCase {

    /**
     * O papel de cada cadastro do grupo que já tem conta ativa. Só para gestor.
     */
    List<MemberRoleResult> execute(ListMemberRolesCommand command);
}
