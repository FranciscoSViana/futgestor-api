package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.ImportOpeningBalancesCommand;
import com.futgestorapi.billing.application.result.ImportOpeningBalancesResult;

public interface ImportOpeningBalancesUseCase {

    ImportOpeningBalancesResult execute(ImportOpeningBalancesCommand command);
}
