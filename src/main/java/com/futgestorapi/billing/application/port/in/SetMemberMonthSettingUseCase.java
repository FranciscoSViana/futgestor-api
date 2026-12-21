package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.SetMemberMonthSettingCommand;

public interface SetMemberMonthSettingUseCase {

    void execute(SetMemberMonthSettingCommand command);
}
