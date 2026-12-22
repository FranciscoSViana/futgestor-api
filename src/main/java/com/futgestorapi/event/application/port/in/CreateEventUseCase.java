package com.futgestorapi.event.application.port.in;

import com.futgestorapi.event.application.command.CreateEventCommand;
import com.futgestorapi.event.application.result.EventResult;

public interface CreateEventUseCase {

    EventResult execute(CreateEventCommand command);
}
