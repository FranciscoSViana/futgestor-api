package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.CancelChargeCommand;
import com.futgestorapi.billing.application.result.CancelChargeResult;

public interface CancelChargeUseCase {

    CancelChargeResult execute(CancelChargeCommand command);
}
