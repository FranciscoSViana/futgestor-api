package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.MonthClosureEvent;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

public interface ListMonthClosureEventsPort {

    /**
     * Mais recentes primeiro.
     */
    List<MonthClosureEvent> findEventsByGroup(GroupId groupId);
}
