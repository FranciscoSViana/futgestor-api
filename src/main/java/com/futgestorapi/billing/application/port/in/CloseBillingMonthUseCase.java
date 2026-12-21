package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.CloseBillingMonthCommand;
import com.futgestorapi.billing.application.result.BillingMonthResult;

public interface CloseBillingMonthUseCase {

    BillingMonthResult execute(CloseBillingMonthCommand command);
}
