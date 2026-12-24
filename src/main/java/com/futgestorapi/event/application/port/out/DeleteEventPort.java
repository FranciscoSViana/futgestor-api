package com.futgestorapi.event.application.port.out;

import com.futgestorapi.event.domain.model.EventId;
import com.futgestorapi.shared.domain.model.GroupId;

public interface DeleteEventPort {

    /**
     * Sempre filtrado pelo grupo: evento de outro grupo equivale a inexistente (nada é apagado).
     */
    void deleteByIdAndGroup(EventId id, GroupId groupId);
}
