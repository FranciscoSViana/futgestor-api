package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.SetOpeningBalanceCommand;
import com.futgestorapi.billing.application.result.SetOpeningBalanceResult;

public interface SetOpeningBalanceUseCase {

    SetOpeningBalanceResult execute(SetOpeningBalanceCommand command);
}
