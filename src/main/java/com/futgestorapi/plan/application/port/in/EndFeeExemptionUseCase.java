package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.command.EndFeeExemptionCommand;
import com.futgestorapi.plan.application.result.FeeExemptionResult;

public interface EndFeeExemptionUseCase {

    FeeExemptionResult execute(EndFeeExemptionCommand command);
}
