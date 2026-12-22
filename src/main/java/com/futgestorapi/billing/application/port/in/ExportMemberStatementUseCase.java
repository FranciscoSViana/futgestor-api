package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.ExportMemberStatementCommand;
import com.futgestorapi.billing.application.result.ExportFileResult;

public interface ExportMemberStatementUseCase {

    ExportFileResult execute(ExportMemberStatementCommand command);
}
