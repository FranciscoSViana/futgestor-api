package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.ExportMonthChargesCommand;
import com.futgestorapi.billing.application.result.ExportFileResult;

public interface ExportMonthChargesUseCase {

    ExportFileResult execute(ExportMonthChargesCommand command);
}
