package com.futgestorapi.event.application.port.in;

import com.futgestorapi.event.application.command.UpdateEventCommand;
import com.futgestorapi.event.application.result.EventResult;

public interface UpdateEventUseCase {

    EventResult execute(UpdateEventCommand command);
}
