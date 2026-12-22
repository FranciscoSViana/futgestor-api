package com.futgestorapi.event.application.port.in;

import com.futgestorapi.event.application.command.ListEventsCommand;
import com.futgestorapi.event.application.result.EventSummaryResult;

import java.util.List;

public interface ListEventsUseCase {

    List<EventSummaryResult> execute(ListEventsCommand command);
}
