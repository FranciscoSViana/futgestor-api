package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.GenerateMonthChargesCommand;
import com.futgestorapi.billing.application.result.GenerateMonthChargesResult;

public interface GenerateMonthChargesUseCase {

    GenerateMonthChargesResult execute(GenerateMonthChargesCommand command);
}
