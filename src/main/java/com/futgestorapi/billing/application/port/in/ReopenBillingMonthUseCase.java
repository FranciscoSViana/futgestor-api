package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.ReopenBillingMonthCommand;
import com.futgestorapi.billing.application.result.BillingMonthResult;

public interface ReopenBillingMonthUseCase {

    BillingMonthResult execute(ReopenBillingMonthCommand command);
}
