package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.command.SetMonthlyFeeCommand;
import com.futgestorapi.plan.application.result.MonthlyFeeResult;

public interface SetMonthlyFeeUseCase {

    MonthlyFeeResult execute(SetMonthlyFeeCommand command);
}
