package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.ListBillingMonthsCommand;
import com.futgestorapi.billing.application.result.BillingMonthsResult;

public interface ListBillingMonthsUseCase {

    BillingMonthsResult execute(ListBillingMonthsCommand command);
}
