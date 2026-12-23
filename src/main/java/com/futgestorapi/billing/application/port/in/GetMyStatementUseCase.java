package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.result.MemberStatementResult;
import com.futgestorapi.shared.domain.model.GroupId;

/**
 * Extrato do próprio membro (o da sessão). Lança 404 se a conta não tem cadastro vinculado.
 */
public interface GetMyStatementUseCase {

    MemberStatementResult execute(GroupId groupId, String requestedBy);
}
