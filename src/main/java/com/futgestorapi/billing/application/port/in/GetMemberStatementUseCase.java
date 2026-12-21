package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.GetMemberStatementCommand;
import com.futgestorapi.billing.application.result.MemberStatementResult;

public interface GetMemberStatementUseCase {

    MemberStatementResult execute(GetMemberStatementCommand command);
}
