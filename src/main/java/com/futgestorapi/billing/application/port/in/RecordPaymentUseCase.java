package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.RecordPaymentCommand;
import com.futgestorapi.billing.application.result.RecordPaymentResult;

public interface RecordPaymentUseCase {

    RecordPaymentResult execute(RecordPaymentCommand command);
}
