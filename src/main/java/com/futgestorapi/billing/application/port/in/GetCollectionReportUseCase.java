package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.GetCollectionReportCommand;
import com.futgestorapi.billing.application.result.CollectionReportResult;

public interface GetCollectionReportUseCase {

    CollectionReportResult execute(GetCollectionReportCommand command);
}
