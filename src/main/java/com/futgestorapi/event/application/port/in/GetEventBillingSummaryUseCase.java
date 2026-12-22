package com.futgestorapi.event.application.port.in;

import com.futgestorapi.event.application.command.GetEventBillingSummaryCommand;
import com.futgestorapi.event.application.result.EventBillingSummaryResult;

public interface GetEventBillingSummaryUseCase {

    EventBillingSummaryResult execute(GetEventBillingSummaryCommand command);
}
