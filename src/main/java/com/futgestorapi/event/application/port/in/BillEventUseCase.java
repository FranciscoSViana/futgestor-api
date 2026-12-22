package com.futgestorapi.event.application.port.in;

import com.futgestorapi.event.application.command.BillEventCommand;
import com.futgestorapi.event.application.result.BillEventResult;

public interface BillEventUseCase {

    BillEventResult execute(BillEventCommand command);
}
