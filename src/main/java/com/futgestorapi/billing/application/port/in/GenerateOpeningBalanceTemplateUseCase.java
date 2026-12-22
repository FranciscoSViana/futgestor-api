package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.GenerateOpeningBalanceTemplateCommand;
import com.futgestorapi.billing.application.result.OpeningBalanceTemplateResult;

public interface GenerateOpeningBalanceTemplateUseCase {

    OpeningBalanceTemplateResult execute(GenerateOpeningBalanceTemplateCommand command);
}
