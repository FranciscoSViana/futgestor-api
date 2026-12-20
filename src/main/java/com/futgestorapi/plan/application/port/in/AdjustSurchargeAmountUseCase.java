package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.command.AdjustSurchargeAmountCommand;
import com.futgestorapi.plan.application.result.SurchargeResult;

public interface AdjustSurchargeAmountUseCase {

    SurchargeResult execute(AdjustSurchargeAmountCommand command);
}
