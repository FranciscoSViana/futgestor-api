package com.futgestorapi.event.application.port.in;

import com.futgestorapi.event.application.command.GetEventCommand;
import com.futgestorapi.event.application.result.EventResult;

public interface GetEventUseCase {

    EventResult execute(GetEventCommand command);
}
