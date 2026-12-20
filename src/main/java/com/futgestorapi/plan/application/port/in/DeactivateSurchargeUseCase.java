package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.command.DeactivateSurchargeCommand;
import com.futgestorapi.plan.application.result.SurchargeResult;

public interface DeactivateSurchargeUseCase {

    SurchargeResult execute(DeactivateSurchargeCommand command);
}
