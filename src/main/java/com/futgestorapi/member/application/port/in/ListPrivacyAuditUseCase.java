package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.command.ListPrivacyAuditCommand;
import com.futgestorapi.member.application.result.PrivacyAuditEntryResult;

import java.util.List;

public interface ListPrivacyAuditUseCase {

    /**
     * Os registros mais recentes primeiro. Só o gestor.
     */
    List<PrivacyAuditEntryResult> execute(ListPrivacyAuditCommand command);
}
