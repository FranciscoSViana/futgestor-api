package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.GenerateMonthForAllGroupsCommand;
import com.futgestorapi.billing.application.result.GenerateMonthForAllGroupsResult;

public interface GenerateMonthForAllGroupsUseCase {

    GenerateMonthForAllGroupsResult execute(GenerateMonthForAllGroupsCommand command);
}
