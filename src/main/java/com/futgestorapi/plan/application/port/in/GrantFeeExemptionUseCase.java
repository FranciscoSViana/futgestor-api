package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.command.GrantFeeExemptionCommand;
import com.futgestorapi.plan.application.result.FeeExemptionResult;

public interface GrantFeeExemptionUseCase {

    FeeExemptionResult execute(GrantFeeExemptionCommand command);
}
