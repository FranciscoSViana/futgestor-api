package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.GetDelinquencyReportCommand;
import com.futgestorapi.billing.application.result.DelinquencyReportResult;

public interface GetDelinquencyReportUseCase {

    DelinquencyReportResult execute(GetDelinquencyReportCommand command);
}
