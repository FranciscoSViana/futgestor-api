package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;
import java.util.UUID;

public interface ListEventChargesPort {

    /**
     * Todas as cobranças do evento (inclusive canceladas). Sempre filtrado pelo grupo.
     */
    List<Charge> findByGroupAndEvent(GroupId groupId, UUID eventId);
}
