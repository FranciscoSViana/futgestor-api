package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.GetDelinquencyReportCommand;
import com.futgestorapi.billing.application.result.ExportFileResult;

public interface ExportDelinquencyReportUseCase {

    ExportFileResult execute(GetDelinquencyReportCommand command);
}
