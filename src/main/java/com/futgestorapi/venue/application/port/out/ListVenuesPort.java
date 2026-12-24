package com.futgestorapi.venue.application.port.out;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.venue.domain.model.Venue;

import java.util.List;

public interface ListVenuesPort {

    /**
     * Ordenadas por nome.
     */
    List<Venue> findByGroup(GroupId groupId);
}
