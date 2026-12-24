package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.command.ExportMemberDataCommand;
import com.futgestorapi.member.application.result.MemberPersonalDataResult;

public interface ExportMemberDataUseCase {

    /**
     * Só o gestor. Cada exportação fica registrada na trilha de privacidade.
     */
    MemberPersonalDataResult execute(ExportMemberDataCommand command);
}
