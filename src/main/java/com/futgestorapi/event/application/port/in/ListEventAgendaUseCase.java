package com.futgestorapi.event.application.port.in;

import com.futgestorapi.event.application.command.ListEventAgendaCommand;
import com.futgestorapi.event.application.result.EventAgendaItemResult;

import java.util.List;

public interface ListEventAgendaUseCase {

    /**
     * Eventos de hoje em diante, do mais próximo para o mais distante.
     */
    List<EventAgendaItemResult> execute(ListEventAgendaCommand command);
}
