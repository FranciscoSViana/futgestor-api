package com.futgestorapi.event.application.port.out;

import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadEventPort {

    /**
     * Sempre filtrado pelo grupo: evento de outro grupo equivale a inexistente.
     */
    Optional<Event> findByIdAndGroup(EventId id, GroupId groupId);
}
