package com.futgestorapi.event.application.port.in;

import com.futgestorapi.event.application.command.DeleteEventCommand;

public interface DeleteEventUseCase {

    /**
     * Exclui o evento e a lista de participantes. Recusa (409) se o evento já gerou alguma cobrança.
     */
    void execute(DeleteEventCommand command);
}
