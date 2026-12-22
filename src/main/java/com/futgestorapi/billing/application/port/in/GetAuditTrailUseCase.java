package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.GetAuditTrailCommand;
import com.futgestorapi.billing.application.result.AuditTrailResult;

public interface GetAuditTrailUseCase {

    AuditTrailResult execute(GetAuditTrailCommand command);
}
