package com.futgestorapi.event.application.port.in;

import com.futgestorapi.event.application.command.PreviewEventSplitCommand;
import com.futgestorapi.event.application.result.EventSplitResult;

public interface PreviewEventSplitUseCase {

    EventSplitResult execute(PreviewEventSplitCommand command);
}
