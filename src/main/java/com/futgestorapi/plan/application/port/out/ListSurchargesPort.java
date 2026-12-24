package com.futgestorapi.plan.application.port.out;

import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

public interface ListSurchargesPort {

    /**
     * Ordenados pelo primeiro mês e depois pelo nome.
     */
    List<Surcharge> findByGroup(GroupId groupId);
}
