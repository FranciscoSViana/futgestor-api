package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.command.ChangeSurchargeExemptionCommand;
import com.futgestorapi.plan.application.result.SurchargeResult;

public interface ChangeSurchargeExemptionUseCase {

    SurchargeResult execute(ChangeSurchargeExemptionCommand command);
}
