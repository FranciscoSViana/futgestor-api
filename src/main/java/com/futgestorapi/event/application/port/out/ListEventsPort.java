package com.futgestorapi.event.application.port.out;

import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

public interface ListEventsPort {

    /**
     * Do evento mais recente para o mais antigo.
     */
    List<Event> findByGroup(GroupId groupId);
}
