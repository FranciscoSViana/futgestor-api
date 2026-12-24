package com.futgestorapi.event.application.port.out;

import com.futgestorapi.event.domain.model.Event;

public interface SaveEventPort {

    Event save(Event event);
}
