package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.command.CreateSurchargeCommand;
import com.futgestorapi.plan.application.result.SurchargeResult;

public interface CreateSurchargeUseCase {

    SurchargeResult execute(CreateSurchargeCommand command);
}
