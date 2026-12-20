package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.command.UpdateFeePolicyCommand;
import com.futgestorapi.plan.application.result.FeePolicyResult;

public interface UpdateFeePolicyUseCase {

    FeePolicyResult execute(UpdateFeePolicyCommand command);
}
