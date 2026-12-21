package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.RegenerateMonthChargesCommand;
import com.futgestorapi.billing.application.result.RegenerateMonthChargesResult;

public interface RegenerateMonthChargesUseCase {

    RegenerateMonthChargesResult execute(RegenerateMonthChargesCommand command);
}
