package com.futgestorapi.event.application.port.in;

import com.futgestorapi.event.application.command.SetEventParticipantsCommand;
import com.futgestorapi.event.application.result.EventResult;

public interface SetEventParticipantsUseCase {

    EventResult execute(SetEventParticipantsCommand command);
}
